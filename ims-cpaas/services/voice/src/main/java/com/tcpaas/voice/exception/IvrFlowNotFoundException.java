package com.tcpaas.voice.exception;

public class IvrFlowNotFoundException extends RuntimeException {
    public IvrFlowNotFoundException(String flowId) {
        super("IVR flow not found: " + flowId);
    }
}
