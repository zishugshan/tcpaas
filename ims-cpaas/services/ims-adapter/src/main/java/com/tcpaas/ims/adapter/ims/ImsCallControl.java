package com.tcpaas.ims.adapter.ims;

import com.tcpaas.ims.adapter.diameter.DiameterMessageBuilder;
import com.tcpaas.ims.adapter.diameter.DiameterNodeManager;
import com.tcpaas.ims.adapter.event.ImsEvent;
import com.tcpaas.ims.adapter.event.ImsEventPublisher;
import com.tcpaas.ims.adapter.model.*;
import com.tcpaas.ims.adapter.service.*;
import com.tcpaas.ims.adapter.sip.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sip.ClientTransaction;
import javax.sip.Dialog;
import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsCallControl {

    private final SipSessionManager sipSessionManager;
    private final SipRequestBuilder sipRequestBuilder;
    private final SipProviderManager sipProviderManager;
    private final SipRoutingService sipRoutingService;
    private final DiameterNodeManager diameterNodeManager;
    private final DiameterMessageBuilder diameterMessageBuilder;
    private final ImsServiceProfileService profileService;
    private final MediaRelayService mediaRelayService;
    private final ImsEventPublisher eventPublisher;
    private final ImsCharging imsCharging;

    private final ConcurrentHashMap<String, String> sessionToDialogMap = new ConcurrentHashMap<>();
    private final ScheduledExecutorService timerExecutor =
            Executors.newScheduledThreadPool(4, r -> {
                Thread t = new Thread(r, "ims-call-timer");
                t.setDaemon(true);
                return t;
            });

    @jakarta.annotation.PostConstruct
    public void initTimer() {
    }

    @PostConstruct
    public void init() {
        log.info("IMS Call Control initialized");
    }

    public SipSession createCall(String fromUri, String toUri, String fromDisplay,
                                  String toDisplay, String sdpOffer) {
        SipSession session = SipSession.createNew(fromUri, toUri);
        session.setSdpOffer(sdpOffer);

        try {
            String outboundProxy = sipRoutingService.resolveOutboundProxy(null);
            List<String> routes = new ArrayList<>();
            if (outboundProxy != null) {
                routes.add(outboundProxy);
            }

            String routeHeader = sipRoutingService.resolveRouteHeader(toUri);
            if (routeHeader != null) {
                routes.add(routeHeader);
            }

            String branchId = SipHeaderUtils.buildBranchId();
            String contactUri = "sip:tcpaas-ims@" + outboundProxy;

            javax.sip.message.Request invite = sipRequestBuilder.buildInvite(
                    fromUri, toUri, fromDisplay, toDisplay,
                    session.getCallId(), branchId, 1, sdpOffer, contactUri, routes);

            SipTransaction tx = SipTransaction.createClient("INVITE", 30000);
            tx.setCallId(session.getCallId());
            tx.setCseq("1");
            tx.setRequest(com.tcpaas.ims.adapter.model.SipMessage.builder()
                    .method("INVITE").callId(session.getCallId()).build());

            sipSessionManager.createSession(session);
            sipSessionManager.registerTransaction(tx);

            ClientTransaction clientTx = sipProviderManager.sendRequest(invite, "UDP");
            session.setClientTransactionId(clientTx.getBranchId());

            Dialog dialog = clientTx.getDialog();
            if (dialog != null) {
                session.setDialog(dialog);
                sipSessionManager.registerDialog(dialog.getDialogId(), session.getSessionId());
            }

            profileService.evaluateIfcs("default", "INVITE", List.of(sdpOffer), fromUri, toUri);

            timerExecutor.schedule(() -> {
                if (session.getState() == SipSession.SessionState.INITIATING ||
                        session.getState() == SipSession.SessionState.PROCEEDING) {
                    session.setState(SipSession.SessionState.TERMINATED);
                }
            }, 30, TimeUnit.SECONDS);

            log.info("Created IMS call: session={} from={} to={}",
                    session.getSessionId(), fromUri, toUri);

        } catch (Exception e) {
            log.error("Failed to create call: {}", e.getMessage());
            session.setState(SipSession.SessionState.TERMINATED);
            throw new RuntimeException("Call creation failed: " + e.getMessage());
        }

        return session;
    }

    public void hangupCall(String sessionId) {
        SipSession session = sipSessionManager.getSession(sessionId).orElse(null);
        if (session == null) {
            log.warn("Session not found for hangup: {}", sessionId);
            return;
        }

        try {
            if (session.getDialog() != null) {
                String branchId = SipHeaderUtils.buildBranchId();
                javax.sip.message.Request bye = sipRequestBuilder.buildBye(session.getDialog(), branchId);
                sipProviderManager.sendRequest(bye, "UDP");

                imsCharging.stopCharging(session.getChargingCorrelationId());
            }

            session.setState(SipSession.SessionState.TERMINATED);
            sipSessionManager.updateSession(session);

            if (session.getMediaSessionId() != null) {
                mediaRelayService.destroyMediaSession(session.getMediaSessionId());
            }

            eventPublisher.publishCallEvent(
                    ImsEvent.create(ImsEvent.EventType.SIP_CALL_TERMINATED,
                            ImsEvent.EventSource.CALL_CONTROL, sessionId));

            log.info("Hangup call: session={}", sessionId);
        } catch (Exception e) {
            log.error("Failed to hangup call {}: {}", sessionId, e.getMessage());
            session.setState(SipSession.SessionState.TERMINATED);
        }
    }

    public void modifySession(String sessionId, String sdpOffer) {
        SipSession session = sipSessionManager.getSession(sessionId).orElse(null);
        if (session == null || session.getDialog() == null) {
            throw new IllegalArgumentException("Session not found or no dialog: " + sessionId);
        }

        try {
            session.setSdpOffer(sdpOffer);
            sipSessionManager.updateSession(session);
            log.info("Modified session {} with new SDP", sessionId);
        } catch (Exception e) {
            log.error("Failed to modify session {}: {}", sessionId, e.getMessage());
            throw new RuntimeException("Session modification failed", e);
        }
    }

    public SipSession getSession(String sessionId) {
        return sipSessionManager.getSession(sessionId).orElse(null);
    }

    public List<Map<String, Object>> listActiveCalls() {
        List<Map<String, Object>> calls = new ArrayList<>();
        for (SipSession session : sipSessionManager.listSessions()) {
            if (session.getState() != SipSession.SessionState.TERMINATED) {
                Map<String, Object> info = new LinkedHashMap<>();
                info.put("sessionId", session.getSessionId());
                info.put("callId", session.getCallId());
                info.put("from", session.getFromUri());
                info.put("to", session.getToUri());
                info.put("state", session.getState().name());
                info.put("duration", System.currentTimeMillis() - session.getCreatedTimestamp());
                calls.add(info);
            }
        }
        return calls;
    }

    public Map<String, Object> getCallStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("activeSessions", sipSessionManager.getActiveSessionCount());
        stats.put("activeTransactions", sipSessionManager.getActiveTransactionCount());
        stats.put("mediaSessions", mediaRelayService.getActiveSessionCount());
        stats.put("mediaRelays", mediaRelayService.getActiveRelayCount());
        return stats;
    }
}
