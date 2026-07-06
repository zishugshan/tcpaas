package com.tcpaas.voice.exception;

public class VoiceCallNotFoundException extends RuntimeException {
    public VoiceCallNotFoundException(String callId) {
        super("Voice call not found: " + callId);
    }
}
