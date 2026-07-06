package com.tcpaas.ims.adapter.sip;

import com.tcpaas.ims.adapter.model.SipSession;
import com.tcpaas.ims.adapter.model.SipTransaction;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sip.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class SipSessionManager {

    private final ConcurrentHashMap<String, SipSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, SipSession> callIdIndex = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, SipTransaction> transactions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> dialogSessions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor;

    @Value("${sip.stack.timeouts.timer-td:32000}")
    private long sessionTimeoutMs;

    public SipSessionManager() {
        this.cleanupExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sip-session-cleanup");
            t.setDaemon(true);
            return t;
        });
    }

    @PostConstruct
    public void init() {
        cleanupExecutor.scheduleAtFixedRate(this::cleanupExpiredSessions,
                sessionTimeoutMs, sessionTimeoutMs / 2, TimeUnit.MILLISECONDS);
        log.info("SIP session manager initialized with cleanup interval: {}ms", sessionTimeoutMs / 2);
    }

    public String createSession(SipSession session) {
        sessions.put(session.getSessionId(), session);
        callIdIndex.put(session.getCallId(), session);
        log.debug("Created SIP session: {} callId={} from={} to={}",
                session.getSessionId(), session.getCallId(),
                session.getFromUri(), session.getToUri());
        return session.getSessionId();
    }

    public Optional<SipSession> getSession(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public SipSession getSessionByCallId(String callId) {
        return callIdIndex.get(callId);
    }

    public void updateSession(SipSession session) {
        session.touch();
        sessions.put(session.getSessionId(), session);
        callIdIndex.put(session.getCallId(), session);
    }

    public void removeSession(String sessionId) {
        SipSession session = sessions.remove(sessionId);
        if (session != null) {
            callIdIndex.remove(session.getCallId());
            if (session.getDialog() != null) {
                String dialogId = session.getDialog().getDialogId();
                Set<String> dialogSess = dialogSessions.get(dialogId);
                if (dialogSess != null) {
                    dialogSess.remove(sessionId);
                    if (dialogSess.isEmpty()) dialogSessions.remove(dialogId);
                }
            }
            log.debug("Removed SIP session: {}", sessionId);
        }
    }

    public void registerDialog(String dialogId, String sessionId) {
        dialogSessions.computeIfAbsent(dialogId, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
    }

    public List<SipSession> getSessionsByDialog(String dialogId) {
        Set<String> sessionIds = dialogSessions.get(dialogId);
        if (sessionIds == null) return Collections.emptyList();
        return sessionIds.stream()
                .map(sessions::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public String registerTransaction(SipTransaction transaction) {
        String txId = transaction.getTransactionId() != null ?
                transaction.getTransactionId() : UUID.randomUUID().toString();
        transaction.setTransactionId(txId);
        transactions.put(txId, transaction);
        return txId;
    }

    public SipTransaction getTransaction(String transactionId) {
        return transactions.get(transactionId);
    }

    public SipTransaction getTransaction(String callId, String cseq) {
        for (SipTransaction tx : transactions.values()) {
            if (tx.getCallId() != null && tx.getCallId().equals(callId)) {
                if (cseq == null || (tx.getCseq() != null && tx.getCseq().equals(cseq))) {
                    return tx;
                }
            }
        }
        return null;
    }

    public void removeTransaction(String transactionId) {
        transactions.remove(transactionId);
    }

    public void cleanupExpiredSessions() {
        long now = System.currentTimeMillis();
        List<String> expiredSessions = new ArrayList<>();
        for (Map.Entry<String, SipSession> entry : sessions.entrySet()) {
            if (entry.getValue().isExpired(sessionTimeoutMs)) {
                expiredSessions.add(entry.getKey());
            }
        }
        for (String sessionId : expiredSessions) {
            SipSession session = sessions.get(sessionId);
            if (session != null) {
                session.setState(SipSession.SessionState.TERMINATED);
                removeSession(sessionId);
                log.debug("Cleaned up expired SIP session: {}", sessionId);
            }
        }

        List<String> expiredTransactions = new ArrayList<>();
        for (Map.Entry<String, SipTransaction> entry : transactions.entrySet()) {
            if (entry.getValue().isTimedOut()) {
                expiredTransactions.add(entry.getKey());
            }
        }
        for (String txId : expiredTransactions) {
            SipTransaction tx = transactions.remove(txId);
            if (tx != null && tx.getFuture() != null && !tx.getFuture().isDone()) {
                tx.getFuture().completeExceptionally(
                        new TimeoutException("SIP transaction timed out: " + txId));
            }
        }

        if (!expiredSessions.isEmpty() || !expiredTransactions.isEmpty()) {
            log.debug("Cleanup: removed {} expired sessions, {} expired transactions",
                    expiredSessions.size(), expiredTransactions.size());
        }
    }

    public int getActiveSessionCount() { return sessions.size(); }
    public int getActiveTransactionCount() { return transactions.size(); }

    public List<SipSession> listSessions() {
        return new ArrayList<>(sessions.values());
    }

    public List<SipSession> listSessionsByState(SipSession.SessionState state) {
        return sessions.values().stream()
                .filter(s -> s.getState() == state)
                .collect(Collectors.toList());
    }

    public void destroy() {
        cleanupExecutor.shutdown();
        sessions.clear();
        callIdIndex.clear();
        transactions.clear();
        dialogSessions.clear();
    }
}
