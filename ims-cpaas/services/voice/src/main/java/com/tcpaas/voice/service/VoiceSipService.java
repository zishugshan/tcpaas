package com.tcpaas.voice.service;

import com.tcpaas.voice.ims.ImsCallClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceSipService {

    private final ImsCallClient imsCallClient;

    public String initiateSipCall(String from, String to, String sipTrunkId,
                                  Map<String, String> sipHeaders, int timeoutSeconds) {
        log.info("Initiating SIP call: from={}, to={}, trunk={}", from, to, sipTrunkId);
        return imsCallClient.initiateCall(from, to, sipTrunkId, sipHeaders, timeoutSeconds);
    }

    public boolean endSipSession(String sessionId, String callId) {
        log.info("Ending SIP session: sessionId={}, callId={}", sessionId, callId);
        return imsCallClient.endCall(sessionId, callId);
    }

    public boolean sendDtmf(String sessionId, String digits) {
        log.info("Sending DTMF via SIP: sessionId={}, digits={}", sessionId, digits);
        return imsCallClient.sendDtmf(sessionId, digits);
    }

    public boolean updateSipHeaders(String sessionId, Map<String, String> headers) {
        log.info("Updating SIP headers for sessionId={}", sessionId);
        return true;
    }
}
