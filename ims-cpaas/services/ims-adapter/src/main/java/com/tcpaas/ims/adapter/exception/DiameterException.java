package com.tcpaas.ims.adapter.exception;

import lombok.Getter;

@Getter
public class DiameterException extends ImsAdapterException {

    private final long resultCode;

    public DiameterException(String message) {
        super(message, "DIA_ERR_0000", 502);
        this.resultCode = 0;
    }

    public DiameterException(String message, long resultCode) {
        super(message, "DIA_ERR_" + resultCode, 502);
        this.resultCode = resultCode;
    }

    public DiameterException(String message, long resultCode, Throwable cause) {
        super(message, "DIA_ERR_" + resultCode, 502, cause);
        this.resultCode = resultCode;
    }

    public boolean isSuccess() {
        return resultCode >= 2001 && resultCode < 3000;
    }

    public boolean isProtocolError() {
        return resultCode >= 3001 && resultCode < 4000;
    }

    public boolean isTransientFailure() {
        return resultCode >= 4001 && resultCode < 5000;
    }

    public boolean isPermanentFailure() {
        return resultCode >= 5001;
    }
}
