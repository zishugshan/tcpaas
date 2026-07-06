package com.imscpaas.number.exception;

public class NumberAlreadyInUseException extends NumberServiceException {
    public NumberAlreadyInUseException(String phoneNumber) {
        super("NUMBER_ALREADY_IN_USE", "Phone number is already in use: " + phoneNumber);
    }
}
