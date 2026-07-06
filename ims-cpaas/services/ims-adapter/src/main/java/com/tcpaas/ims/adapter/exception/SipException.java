package com.tcpaas.ims.adapter.exception;

public class SipException extends ImsAdapterException {

    private final int sipStatusCode;

    public SipException(String message) {
        super(message, "SIP_ERR_0001", 502);
        this.sipStatusCode = 500;
    }

    public SipException(String message, int sipStatusCode) {
        super(message, "SIP_ERR_" + String.format("%04d", sipStatusCode), 502);
        this.sipStatusCode = sipStatusCode;
    }

    public SipException(String message, Throwable cause) {
        super(message, "SIP_ERR_0001", 502, cause);
        this.sipStatusCode = 500;
    }

    public SipException(String message, int sipStatusCode, Throwable cause) {
        super(message, "SIP_ERR_" + String.format("%04d", sipStatusCode), 502, cause);
        this.sipStatusCode = sipStatusCode;
    }

    public int getSipStatusCode() {
        return sipStatusCode;
    }

    public boolean isSuccess() {
        return sipStatusCode >= 200 && sipStatusCode < 300;
    }

    public boolean isRedirection() {
        return sipStatusCode >= 300 && sipStatusCode < 400;
    }

    public boolean isClientError() {
        return sipStatusCode >= 400 && sipStatusCode < 500;
    }

    public boolean isServerError() {
        return sipStatusCode >= 500 && sipStatusCode < 600;
    }
}
