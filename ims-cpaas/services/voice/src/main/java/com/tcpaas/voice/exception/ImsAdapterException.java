package com.tcpaas.voice.exception;

public class ImsAdapterException extends RuntimeException {
    public ImsAdapterException(String message) {
        super(message);
    }

    public ImsAdapterException(String message, Throwable cause) {
        super(message, cause);
    }
}
