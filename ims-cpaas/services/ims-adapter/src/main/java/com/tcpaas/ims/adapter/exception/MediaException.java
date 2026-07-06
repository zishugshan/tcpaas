package com.tcpaas.ims.adapter.exception;

public class MediaException extends ImsAdapterException {

    public MediaException(String message) {
        super(message, "MED_ERR_0000", 500);
    }

    public MediaException(String message, String errorCode) {
        super(message, errorCode, 500);
    }

    public MediaException(String message, Throwable cause) {
        super(message, "MED_ERR_0000", 500, cause);
    }

    public MediaException(String message, String errorCode, Throwable cause) {
        super(message, errorCode, 500, cause);
    }
}
