package com.imscpaas.number.exception;

public class NumberNotFoundException extends NumberServiceException {
    public NumberNotFoundException(String phoneNumber) {
        super("NUMBER_NOT_FOUND", "Phone number not found: " + phoneNumber);
    }

    public NumberNotFoundException(String field, String value) {
        super("NUMBER_NOT_FOUND", "Phone number not found with " + field + ": " + value);
    }
}
