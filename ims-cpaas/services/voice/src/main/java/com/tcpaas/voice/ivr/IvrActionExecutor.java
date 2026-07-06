package com.tcpaas.voice.ivr;

import com.tcpaas.voice.dto.IvrFlowRequest;
import com.tcpaas.voice.ims.ImsCallClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class IvrActionExecutor {

    private final ImsCallClient imsCallClient;

    @Async("ivrTaskExecutor")
    public CompletableFuture<ActionResult> execute(String callId, String sessionId, IvrFlowRequest.MenuOption option) {
        if (sessionId == null) {
            log.warn("Cannot execute IVR action for call {}: no session ID", callId);
            return CompletableFuture.completedFuture(
                    new ActionResult("hangup", null, "No session"));
        }

        log.info("Executing IVR action for call {}: action={}, target={}",
                callId, option.getAction(), option.getTarget());

        return switch (option.getAction() != null ? option.getAction().toLowerCase() : "hangup") {
            case "play_audio" -> executePlayAudio(callId, sessionId, option);
            case "play_message" -> executePlayMessage(callId, sessionId, option);
            case "transfer" -> executeTransfer(callId, sessionId, option);
            case "voicemail" -> executeVoicemail(callId, sessionId, option);
            case "record_message" -> executeRecordMessage(callId, sessionId, option);
            case "goto_flow" -> executeGotoFlow(callId, option);
            case "hangup" -> executeHangup(callId, sessionId);
            case "menu" -> CompletableFuture.completedFuture(new ActionResult("continue", null, "Continue to menu"));
            case "queue" -> executeQueue(callId, option);
            default -> {
                log.warn("Unknown IVR action: {} for call {}", option.getAction(), callId);
                yield CompletableFuture.completedFuture(new ActionResult("continue", null, "Unknown action"));
            }
        };
    }

    private CompletableFuture<ActionResult> executePlayAudio(String callId, String sessionId, IvrFlowRequest.MenuOption option) {
        String audioUrl = option.getTarget() != null ? option.getTarget() : option.getAudioUrl();
        if (audioUrl != null) {
            imsCallClient.playAudio(sessionId, audioUrl);
        }
        return CompletableFuture.completedFuture(new ActionResult("continue", null, "Audio played"));
    }

    private CompletableFuture<ActionResult> executePlayMessage(String callId, String sessionId, IvrFlowRequest.MenuOption option) {
        String message = option.getMessage() != null ? option.getMessage() : option.getTarget();
        if (message != null) {
            String language = option.getParams() != null ? option.getParams().getOrDefault("language", "en-US") : "en-US";
            imsCallClient.playTextToSpeech(sessionId, message, language);
        }
        return CompletableFuture.completedFuture(new ActionResult("continue", null, "Message played"));
    }

    private CompletableFuture<ActionResult> executeTransfer(String callId, String sessionId, IvrFlowRequest.MenuOption option) {
        String target = option.getTarget();
        if (target != null) {
            String transferType = option.getParams() != null
                    ? option.getParams().getOrDefault("transferType", "blind") : "blind";
            imsCallClient.transferCall(sessionId, target, transferType, Map.of());
            log.info("IVR transfer: call {} transferred to {}", callId, target);
        }
        return CompletableFuture.completedFuture(new ActionResult("completed", null, "Call transferred to " + target));
    }

    private CompletableFuture<ActionResult> executeVoicemail(String callId, String sessionId, IvrFlowRequest.MenuOption option) {
        String target = option.getTarget();
        imsCallClient.playTextToSpeech(sessionId,
                "Please leave a message after the beep. Press the star key when finished.", "en-US");
        log.info("IVR voicemail: call {} directed to voicemail {}", callId, target);
        return CompletableFuture.completedFuture(new ActionResult("completed", null, "Voicemail"));
    }

    private CompletableFuture<ActionResult> executeRecordMessage(String callId, String sessionId, IvrFlowRequest.MenuOption option) {
        imsCallClient.playTextToSpeech(sessionId, "Please record your message after the beep.", "en-US");
        imsCallClient.startRecording(sessionId);
        log.info("IVR record message: call {} recording message", callId);
        return CompletableFuture.completedFuture(new ActionResult("continue", null, "Recording message"));
    }

    private CompletableFuture<ActionResult> executeGotoFlow(String callId, IvrFlowRequest.MenuOption option) {
        String targetFlow = option.getTarget();
        log.info("IVR goto flow: call {} routing to flow {}", callId, targetFlow);
        return CompletableFuture.completedFuture(new ActionResult("goto_flow", targetFlow, "Routing to flow " + targetFlow));
    }

    private CompletableFuture<ActionResult> executeHangup(String callId, String sessionId) {
        imsCallClient.playTextToSpeech(sessionId, "Goodbye.", "en-US");
        imsCallClient.endCall(sessionId, callId);
        log.info("IVR hangup: call {} ended", callId);
        return CompletableFuture.completedFuture(new ActionResult("hangup", null, "Call ended"));
    }

    private CompletableFuture<ActionResult> executeQueue(String callId, IvrFlowRequest.MenuOption option) {
        String queueId = option.getTarget();
        log.info("IVR queue: call {} routing to queue {}", callId, queueId);
        return CompletableFuture.completedFuture(new ActionResult("completed", null, "Routed to queue " + queueId));
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class ActionResult {
        private String nextAction;
        private String target;
        private String message;
    }
}
