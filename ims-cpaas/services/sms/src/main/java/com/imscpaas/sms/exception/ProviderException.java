package com.imscpaas.sms.exception;

import lombok.Getter;

@Getter
public class ProviderException extends SmsException {

    private final String providerName;
    private final boolean retryable;

    public ProviderException(String providerName, String message) {
        super(message, "PROVIDER_ERROR");
        this.providerName = providerName;
        this.retryable = true;
    }

    public ProviderException(String providerName, String message, boolean retryable) {
        super(message, "PROVIDER_ERROR");
        this.providerName = providerName;
        this.retryable = retryable;
    }

    public ProviderException(String providerName, String message, Throwable cause) {
        super(message, "PROVIDER_ERROR", cause);
        this.providerName = providerName;
        this.retryable = true;
    }
}
