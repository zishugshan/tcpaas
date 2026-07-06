package com.tcpaas.voice.ivr;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcpaas.voice.dto.IvrFlowRequest;
import com.tcpaas.voice.event.VoiceEventPublisher;
import com.tcpaas.voice.ims.ImsCallClient;
import com.tcpaas.voice.model.IvrFlow;
import com.tcpaas.voice.model.VoiceCall;
import com.tcpaas.voice.model.VoiceCallStatus;
import com.tcpaas.voice.repository.IvrFlowRepository;
import com.tcpaas.voice.repository.VoiceCallRepository;
import com.tcpaas.voice.service.VoiceWebSocketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class IvrEngine {

    private final IvrFlowRepository ivrFlowRepository;
    private final VoiceCallRepository callRepository;
    private final ImsCallClient imsCallClient;
    private final DtmfCollector dtmfCollector;
    private final IvrActionExecutor actionExecutor;
    private final VoiceEventPublisher eventPublisher;
    private final VoiceWebSocketService webSocketService;
    private final ObjectMapper objectMapper;

    private final Map<String, IvrSession> activeSessions = new ConcurrentHashMap<>();

    @Async("ivrTaskExecutor")
    public void executeFlow(String callId, String flowId) {
        IvrFlow ivrFlow = flowId != null
                ? ivrFlowRepository.findByFlowId(flowId).orElse(null)
                : null;

        if (ivrFlow == null) {
            log.warn("IVR flow {} not found for call {}", flowId, callId);
            playFallbackAndTerminate(callId, "IVR flow not available");
            return;
        }

        VoiceCall voiceCall = callRepository.findByCallId(callId).orElse(null);
        if (voiceCall == null) {
            log.warn("Call {} not found for IVR execution", callId);
            return;
        }

        IvrSession session = new IvrSession(callId, ivrFlow.getFlowId(), ivrFlow.getName());
        session.setCurrentNode("root");
        session.setAttempts(0);
        session.setMaxAttempts(ivrFlow.getMaxAttempts() != null ? ivrFlow.getMaxAttempts() : 3);
        session.setTimeoutSeconds(ivrFlow.getTimeoutSeconds() != null ? ivrFlow.getTimeoutSeconds() : 5);
        activeSessions.put(callId, session);

        log.info("Starting IVR flow '{}' for call {}", ivrFlow.getName(), callId);
        playGreeting(session, ivrFlow);
    }

    private void playGreeting(IvrSession session, IvrFlow ivrFlow) {
        String callId = session.getCallId();
        VoiceCall voiceCall = callRepository.findByCallId(callId).orElse(null);
        if (voiceCall == null) return;

        String sessionId = voiceCall.getSessionId();
        if (sessionId == null) {
            log.warn("No session ID for call {} in IVR", callId);
            return;
        }

        if (ivrFlow.getGreetingAudioUrl() != null && !ivrFlow.getGreetingAudioUrl().isBlank()) {
            imsCallClient.playAudio(sessionId, ivrFlow.getGreetingAudioUrl());
        } else if (ivrFlow.getGreetingMessage() != null && !ivrFlow.getGreetingMessage().isBlank()) {
            imsCallClient.playTextToSpeech(sessionId, ivrFlow.getGreetingMessage(), "en-US");
        }

        int timeoutMs = session.getTimeoutSeconds() * 1000;
        dtmfCollector.startCollection(callId, 1, timeoutMs, "#")
                .thenAccept(digits -> {
                    if (digits == null || digits.isBlank()) {
                        handleNoInput(session, ivrFlow);
                    } else {
                        handleMenuSelection(session, ivrFlow, digits);
                    }
                })
                .exceptionally(e -> {
                    log.error("DTMF collection error for call {}: {}", callId, e.getMessage());
                    handleNoInput(session, ivrFlow);
                    return null;
                });
    }

    private void handleMenuSelection(IvrSession session, IvrFlow ivrFlow, String digits) {
        session.setAttempts(session.getAttempts() + 1);
        log.info("IVR menu selection for call {}: digit='{}', attempt={}/{}",
                session.getCallId(), digits, session.getAttempts(), session.getMaxAttempts());

        Map<String, IvrFlowRequest.MenuOption> menuOptions = getMenuOptions(ivrFlow);
        IvrFlowRequest.MenuOption selected = menuOptions.get(digits);

        if (selected != null) {
            log.info("IVR menu action for call {}: key='{}', action='{}', target='{}'",
                    session.getCallId(), digits, selected.getAction(), selected.getTarget());

            eventPublisher.publishDtmfEvent(session.getCallId(), digits, Map.of(
                    "flowId", ivrFlow.getFlowId(),
                    "action", selected.getAction(),
                    "target", selected.getTarget()
            ));

            webSocketService.broadcastDtmfEvent(session.getCallId(), digits);
            executeAction(session, selected);
        } else if (isCollectMoreDigits(digits, ivrFlow)) {
            String moreDigits = digits;
            dtmfCollector.startCollection(session.getCallId(), 1,
                            session.getTimeoutSeconds() * 1000, "#")
                    .thenAccept(newDigits -> {
                        if (newDigits != null && !newDigits.isBlank()) {
                            handleMenuSelection(session, ivrFlow, moreDigits + newDigits);
                        } else {
                            handleNoInput(session, ivrFlow);
                        }
                    });
        } else if (session.getAttempts() < session.getMaxAttempts()) {
            playInvalidOption(session, ivrFlow);
        } else {
            playFallbackAndTerminate(session.getCallId(), ivrFlow.getFallbackMessage());
        }
    }

    private void handleNoInput(IvrSession session, IvrFlow ivrFlow) {
        session.setAttempts(session.getAttempts() + 1);
        log.info("IVR no input for call {}, attempt={}/{}",
                session.getCallId(), session.getAttempts(), session.getMaxAttempts());

        if (session.getAttempts() < session.getMaxAttempts()) {
            VoiceCall voiceCall = callRepository.findByCallId(session.getCallId()).orElse(null);
            if (voiceCall != null && voiceCall.getSessionId() != null) {
                imsCallClient.playTextToSpeech(voiceCall.getSessionId(),
                        "Sorry, I didn't receive any input. Please try again.", "en-US");
            }
            playGreeting(session, ivrFlow);
        } else {
            playFallbackAndTerminate(session.getCallId(), ivrFlow.getFallbackMessage());
        }
    }

    private void playInvalidOption(IvrSession session, IvrFlow ivrFlow) {
        VoiceCall voiceCall = callRepository.findByCallId(session.getCallId()).orElse(null);
        if (voiceCall != null && voiceCall.getSessionId() != null) {
            imsCallClient.playTextToSpeech(voiceCall.getSessionId(),
                    "Invalid option. Please try again.", "en-US");
        }
        playGreeting(session, ivrFlow);
    }

    private void executeAction(IvrSession session, IvrFlowRequest.MenuOption option) {
        VoiceCall voiceCall = callRepository.findByCallId(session.getCallId()).orElse(null);
        if (voiceCall == null) return;

        actionExecutor.execute(session.getCallId(), voiceCall.getSessionId(), option)
                .thenAccept(result -> {
                    if ("goto_flow".equals(result.getNextAction())) {
                        String nextFlowId = result.getTarget();
                        IvrFlow nextFlow = ivrFlowRepository.findByFlowId(nextFlowId).orElse(null);
                        if (nextFlow != null) {
                            executeFlow(session.getCallId(), nextFlowId);
                        } else {
                            playFallbackAndTerminate(session.getCallId(), "Flow not found");
                        }
                    } else if ("hangup".equals(result.getNextAction()) || "completed".equals(result.getNextAction())) {
                        activeSessions.remove(session.getCallId());
                        if (voiceCall.getSessionId() != null) {
                            imsCallClient.endCall(voiceCall.getSessionId(), session.getCallId());
                        }
                    } else if ("continue".equals(result.getNextAction())) {
                        IvrFlow currentFlow = ivrFlowRepository.findByFlowId(session.getFlowId()).orElse(null);
                        if (currentFlow != null) {
                            playGreeting(session, currentFlow);
                        }
                    } else {
                        activeSessions.remove(session.getCallId());
                    }
                });
    }

    private void playFallbackAndTerminate(String callId, String fallbackMessage) {
        VoiceCall voiceCall = callRepository.findByCallId(callId).orElse(null);
        if (voiceCall != null && voiceCall.getSessionId() != null) {
            if (fallbackMessage != null && !fallbackMessage.isBlank()) {
                imsCallClient.playTextToSpeech(voiceCall.getSessionId(), fallbackMessage, "en-US");
            } else {
                imsCallClient.playTextToSpeech(voiceCall.getSessionId(),
                        "Thank you for calling. Goodbye.", "en-US");
            }
            imsCallClient.endCall(voiceCall.getSessionId(), callId);
        }
        activeSessions.remove(callId);

        callRepository.findByCallId(callId).ifPresent(call -> {
            call.setStatus(VoiceCallStatus.COMPLETED);
            callRepository.save(call);
        });
    }

    @Async("ivrTaskExecutor")
    public void processDtmf(String callId, String flowId, String digits) {
        IvrSession session = activeSessions.get(callId);
        IvrFlow ivrFlow = ivrFlowRepository.findByFlowId(flowId).orElse(null);

        if (session == null || ivrFlow == null) {
            log.warn("No active IVR session for call {}, flow {}", callId, flowId);
            return;
        }

        dtmfCollector.stopCollection(callId);
        handleMenuSelection(session, ivrFlow, digits);
    }

    private Map<String, IvrFlowRequest.MenuOption> getMenuOptions(IvrFlow ivrFlow) {
        if (ivrFlow.getMenuOptions() == null || ivrFlow.getMenuOptions().isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(ivrFlow.getMenuOptions(),
                    new TypeReference<Map<String, IvrFlowRequest.MenuOption>>() {});
        } catch (Exception e) {
            log.error("Failed to parse menu options for flow {}", ivrFlow.getFlowId(), e);
            return Map.of();
        }
    }

    private boolean isCollectMoreDigits(String digits, IvrFlow ivrFlow) {
        Map<String, IvrFlowRequest.MenuOption> options = getMenuOptions(ivrFlow);
        if (options.isEmpty()) return false;
        return options.keySet().stream().anyMatch(k -> k.startsWith(digits) && !k.equals(digits));
    }

    public IvrSession getSession(String callId) {
        return activeSessions.get(callId);
    }

    public void endSession(String callId) {
        IvrSession session = activeSessions.remove(callId);
        if (session != null) {
            dtmfCollector.stopCollection(callId);
            log.info("IVR session ended for call {}", callId);
        }
    }

    public boolean hasActiveSession(String callId) {
        return activeSessions.containsKey(callId);
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class IvrSession {
        private String callId;
        private String flowId;
        private String flowName;
        private String currentNode;
        private int attempts;
        private int maxAttempts;
        private int timeoutSeconds;
        private Map<String, Object> variables = new HashMap<>();

        public IvrSession(String callId, String flowId, String flowName) {
            this.callId = callId;
            this.flowId = flowId;
            this.flowName = flowName;
        }
    }
}
