package com.tcpaas.ims.adapter.exception;

import lombok.Getter;

@Getter
public class ImsAdapterException extends RuntimeException {

    private final String errorCode;
    private final int httpStatus;

    public ImsAdapterException(String message) {
        super(message);
        this.errorCode = "IMS_ERR_0000";
        this.httpStatus = 500;
    }

    public ImsAdapterException(String message, String errorCode, int httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ImsAdapterException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "IMS_ERR_0000";
        this.httpStatus = 500;
    }

    public ImsAdapterException(String message, String errorCode, int httpStatus, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }
}
