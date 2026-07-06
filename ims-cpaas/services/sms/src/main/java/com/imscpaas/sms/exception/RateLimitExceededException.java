package com.imscpaas.sms.exception;

import lombok.Getter;

@Getter
public class RateLimitExceededException extends SmsException {

    private final String tenantId;
    private final long retryAfterMillis;

    public RateLimitExceededException(String tenantId, long retryAfterMillis) {
        super("Rate limit exceeded for tenant: " + tenantId +
              ". Retry after " + retryAfterMillis + "ms", "RATE_LIMIT_EXCEEDED");
        this.tenantId = tenantId;
        this.retryAfterMillis = retryAfterMillis;
    }
}
