package com.tcpaas.voice.exception;

public class CallQueueNotFoundException extends RuntimeException {
    public CallQueueNotFoundException(String queueId) {
        super("Call queue not found: " + queueId);
    }
}
