package com.imscpaas.sms.exception;

import lombok.Getter;

@Getter
public class SmsException extends RuntimeException {

    private final String errorCode;

    public SmsException(String message) {
        super(message);
        this.errorCode = "SMS_ERROR";
    }

    public SmsException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public SmsException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "SMS_ERROR";
    }

    public SmsException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}
