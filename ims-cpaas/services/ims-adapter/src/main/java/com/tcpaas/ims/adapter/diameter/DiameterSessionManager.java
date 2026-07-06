package com.tcpaas.ims.adapter.diameter;

import com.tcpaas.ims.adapter.model.DiameterMessage;
import com.tcpaas.ims.adapter.model.DiameterSession;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class DiameterSessionManager {

    private final ConcurrentHashMap<String, DiameterSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, DiameterSession> hopByHopIndex = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor;

    public DiameterSessionManager() {
        this.cleanupExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "diameter-session-cleanup");
            t.setDaemon(true);
            return t;
        });
    }

    @PostConstruct
    public void init() {
        cleanupExecutor.scheduleAtFixedRate(this::cleanupExpiredSessions, 30, 30, TimeUnit.SECONDS);
        log.info("Diameter session manager initialized");
    }

    public String createSession(DiameterSession session) {
        sessions.put(session.getSessionId(), session);
        if (session.getLastRequest() != null) {
            hopByHopIndex.put(session.getLastRequest().getHopByHopId(), session);
        }
        log.debug("Created Diameter session: {} for subscriber {}",
                session.getSessionId(), session.getPublicIdentity());
        return session.getSessionId();
    }

    public Optional<DiameterSession> getSession(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public Optional<DiameterSession> getSessionByHopByHopId(long hopByHopId) {
        return Optional.ofNullable(hopByHopIndex.get(hopByHopId));
    }

    public Optional<DiameterSession> getSessionByIdentity(String publicIdentity) {
        return sessions.values().stream()
                .filter(s -> publicIdentity.equals(s.getPublicIdentity()))
                .findFirst();
    }

    public void updateSession(DiameterSession session) {
        session.touch();
        if (session.getLastRequest() != null) {
            hopByHopIndex.put(session.getLastRequest().getHopByHopId(), session);
        }
        sessions.put(session.getSessionId(), session);
    }

    public void removeSession(String sessionId) {
        DiameterSession session = sessions.remove(sessionId);
        if (session != null) {
            hopByHopIndex.values().removeIf(s -> s.getSessionId().equals(sessionId));
            if (session.getResponseFuture() != null && !session.getResponseFuture().isDone()) {
                session.getResponseFuture().completeExceptionally(
                        new CancellationException("Diameter session removed: " + sessionId));
            }
            log.debug("Removed Diameter session: {}", sessionId);
        }
    }

    public void registerPendingTransaction(DiameterMessage request, DiameterSession session) {
        hopByHopIndex.put(request.getHopByHopId(), session);
        session.setLastRequest(request);
        session.setState(DiameterSession.SessionState.AUTHENTICATING);
        updateSession(session);
    }

    public void completeTransaction(DiameterMessage answer) {
        DiameterSession session = hopByHopIndex.remove(answer.getHopByHopId());
        if (session != null) {
            session.setLastResponse(answer);
            session.setResultCode(answer.getResultCode());
            session.touch();

            if (answer.isSuccess()) {
                if (session.getState() == DiameterSession.SessionState.AUTHENTICATING) {
                    session.setState(DiameterSession.SessionState.AUTHENTICATED);
                } else if (session.getState() == DiameterSession.SessionState.LOCATION_UPDATING) {
                    session.setState(DiameterSession.SessionState.LOCATION_UPDATED);
                }
            } else {
                session.setState(DiameterSession.SessionState.FAILED);
            }

            CompletableFuture<DiameterMessage> future = session.getResponseFuture();
            if (future != null && !future.isDone()) {
                future.complete(answer);
            }

            updateSession(session);
            log.debug("Completed Diameter transaction for session {}: resultCode={}",
                    session.getSessionId(), answer.getResultCode());
        }
    }

    public void cleanupExpiredSessions() {
        long now = System.currentTimeMillis();
        List<String> expired = new ArrayList<>();
        for (Map.Entry<String, DiameterSession> entry : sessions.entrySet()) {
            if (entry.getValue().isExpired()) {
                expired.add(entry.getKey());
            }
        }
        for (String sessionId : expired) {
            DiameterSession session = sessions.get(sessionId);
            if (session != null) {
                session.setState(DiameterSession.SessionState.TERMINATED);
                CompletableFuture<DiameterMessage> future = session.getResponseFuture();
                if (future != null && !future.isDone()) {
                    future.completeExceptionally(
                            new TimeoutException("Diameter session expired: " + sessionId));
                }
                removeSession(sessionId);
            }
        }
        if (!expired.isEmpty()) {
            log.debug("Cleaned up {} expired Diameter sessions", expired.size());
        }
    }

    public int getActiveSessionCount() { return sessions.size(); }
    public int getPendingTransactionCount() { return hopByHopIndex.size(); }

    public List<DiameterSession> listSessions() {
        return new ArrayList<>(sessions.values());
    }

    public List<DiameterSession> listSessionsByState(DiameterSession.SessionState state) {
        return sessions.values().stream()
                .filter(s -> s.getState() == state)
                .collect(Collectors.toList());
    }

    public void destroy() {
        cleanupExecutor.shutdown();
        for (DiameterSession session : sessions.values()) {
            CompletableFuture<DiameterMessage> future = session.getResponseFuture();
            if (future != null && !future.isDone()) {
                future.completeExceptionally(new CancellationException("Shutting down"));
            }
        }
        sessions.clear();
        hopByHopIndex.clear();
    }
}
