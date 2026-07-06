package com.imscpaas.sms.exception;

public class InvalidPhoneNumberException extends SmsException {

    private final String phoneNumber;

    public InvalidPhoneNumberException(String phoneNumber) {
        super("Invalid phone number: " + phoneNumber, "INVALID_PHONE_NUMBER");
        this.phoneNumber = phoneNumber;
    }

    public InvalidPhoneNumberException(String phoneNumber, String reason) {
        super("Invalid phone number '" + phoneNumber + "': " + reason, "INVALID_PHONE_NUMBER");
        this.phoneNumber = phoneNumber;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }
}
