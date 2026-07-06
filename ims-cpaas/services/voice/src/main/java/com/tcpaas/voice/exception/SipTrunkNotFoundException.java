package com.tcpaas.voice.exception;

public class SipTrunkNotFoundException extends RuntimeException {
    public SipTrunkNotFoundException(String trunkId) {
        super("SIP trunk not found: " + trunkId);
    }
}
