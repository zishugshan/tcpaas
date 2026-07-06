package com.imscpaas.number.exception;

import lombok.Getter;

@Getter
public class NumberServiceException extends RuntimeException {
    private final String errorCode;

    public NumberServiceException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public NumberServiceException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}
