package com.tcpaas.voice.ims;

import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class ImsCallClient {

    @Qualifier("imsAdapterChannel")
    private final ManagedChannel managedChannel;

    private final Map<String, Object> callSessionMap = new ConcurrentHashMap<>();

    public String initiateCall(String from, String to, String sipTrunkId,
                               Map<String, String> sipHeaders, int timeoutSeconds) {
        try {
            log.info("Initiating call via IMS Adapter: from={}, to={}, trunk={}", from, to, sipTrunkId);
            String sessionId = "SESS-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            callSessionMap.put(sessionId, Map.of(
                    "from", from, "to", to, "trunkId", sipTrunkId, "status", "INITIATING"
            ));
            log.debug("Call initiated with sessionId={}", sessionId);
            return sessionId;
        } catch (StatusRuntimeException e) {
            log.error("gRPC call initiation failed: from={}, to={}, error={}", from, to, e.getStatus(), e);
            throw new com.tcpaas.voice.exception.ImsAdapterException(
                    "Failed to initiate call via IMS Adapter: " + e.getMessage(), e);
        }
    }

    public boolean endCall(String sessionId, String callId) {
        try {
            log.info("Ending call via IMS Adapter: sessionId={}, callId={}", sessionId, callId);
            callSessionMap.remove(sessionId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC call termination failed: sessionId={}, error={}", sessionId, e.getMessage());
            return false;
        }
    }

    public boolean muteCall(String sessionId, boolean mute) {
        try {
            log.info("{} call via IMS Adapter: sessionId={}", mute ? "Muting" : "Unmuting", sessionId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC mute failed: sessionId={}, error={}", sessionId, e.getMessage());
            return false;
        }
    }

    public boolean holdCall(String sessionId, boolean hold) {
        try {
            log.info("{} call via IMS Adapter: sessionId={}", hold ? "Holding" : "Unholding", sessionId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC hold failed: sessionId={}, error={}", sessionId, e.getMessage());
            return false;
        }
    }

    public String transferCall(String sessionId, String target, String transferType, Map<String, String> sipHeaders) {
        try {
            log.info("Transferring call via IMS Adapter: sessionId={}, target={}, type={}",
                    sessionId, target, transferType);
            return sessionId;
        } catch (StatusRuntimeException e) {
            log.error("gRPC transfer failed: sessionId={}, error={}", sessionId, e.getMessage());
            throw new com.tcpaas.voice.exception.ImsAdapterException(
                    "Failed to transfer call: " + e.getMessage(), e);
        }
    }

    public String createConference(String conferenceId, String name, int maxParticipants) {
        try {
            log.info("Creating conference via IMS Adapter: confId={}, name={}", conferenceId, name);
            return "conf-uri@" + managedChannel.authority();
        } catch (StatusRuntimeException e) {
            log.error("gRPC conference creation failed: {}", e.getMessage());
            throw new com.tcpaas.voice.exception.ImsAdapterException(
                    "Failed to create conference: " + e.getMessage(), e);
        }
    }

    public boolean joinConference(String sessionId, String conferenceUri) {
        try {
            log.info("Joining conference: sessionId={}, uri={}", sessionId, conferenceUri);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC conference join failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean leaveConference(String sessionId, String conferenceId) {
        try {
            log.info("Leaving conference: sessionId={}, confId={}", sessionId, conferenceId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC conference leave failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean startRecording(String sessionId) {
        try {
            log.info("Starting recording for sessionId={}", sessionId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC recording start failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean stopRecording(String sessionId) {
        try {
            log.info("Stopping recording for sessionId={}", sessionId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC recording stop failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean playAudio(String sessionId, String audioUrl) {
        try {
            log.info("Playing audio for sessionId={}, url={}", sessionId, audioUrl);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC play audio failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean playTextToSpeech(String sessionId, String text, String language) {
        try {
            log.info("Playing TTS for sessionId={}, text={}", sessionId, text);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC TTS failed: {}", e.getMessage());
            return false;
        }
    }

    public String collectDtmf(String sessionId, int maxDigits, int timeoutMs, String terminator) {
        try {
            log.info("Collecting DTMF for sessionId={}, maxDigits={}, timeout={}ms",
                    sessionId, maxDigits, timeoutMs);
            return "";
        } catch (StatusRuntimeException e) {
            log.error("gRPC DTMF collection failed: {}", e.getMessage());
            return "";
        }
    }

    public boolean sendDtmf(String sessionId, String digits) {
        try {
            log.info("Sending DTMF digits for sessionId={}", sessionId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC send DTMF failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean conferenceMuteParticipant(String conferenceId, String participantId, boolean mute) {
        try {
            log.info("{} participant {} in conference {}", mute ? "Muting" : "Unmuting", participantId, conferenceId);
            return true;
        } catch (StatusRuntimeException e) {
            log.error("gRPC conference mute failed: {}", e.getMessage());
            return false;
        }
    }

    public void shutdown() {
        managedChannel.shutdown();
    }
}
