package com.imscpaas.number.exception;

public class NumberNotAvailableException extends NumberServiceException {
    public NumberNotAvailableException(String phoneNumber) {
        super("NUMBER_NOT_AVAILABLE", "Phone number is not available: " + phoneNumber);
    }
}
