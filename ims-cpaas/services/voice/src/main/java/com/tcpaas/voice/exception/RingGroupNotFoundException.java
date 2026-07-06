package com.tcpaas.voice.exception;

public class RingGroupNotFoundException extends RuntimeException {
    public RingGroupNotFoundException(String ringGroupId) {
        super("Ring group not found: " + ringGroupId);
    }
}
