package com.tcpaas.voice.exception;

public class InvalidCallStateException extends RuntimeException {
    public InvalidCallStateException(String callId, String currentState, String attemptedAction) {
        super(String.format("Invalid state transition for call %s: cannot perform '%s' in state '%s'",
                callId, attemptedAction, currentState));
    }
}
