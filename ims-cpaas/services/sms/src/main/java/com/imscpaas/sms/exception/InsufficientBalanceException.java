package com.imscpaas.sms.exception;

import java.math.BigDecimal;

public class InsufficientBalanceException extends SmsException {

    private final BigDecimal required;
    private final BigDecimal available;

    public InsufficientBalanceException(BigDecimal required, BigDecimal available) {
        super("Insufficient balance: required " + required + ", available " + available,
              "INSUFFICIENT_BALANCE");
        this.required = required;
        this.available = available;
    }

    public BigDecimal getRequired() {
        return required;
    }

    public BigDecimal getAvailable() {
        return available;
    }
}
