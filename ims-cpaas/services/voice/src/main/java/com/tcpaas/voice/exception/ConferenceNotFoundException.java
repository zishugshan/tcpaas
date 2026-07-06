package com.tcpaas.voice.exception;

public class ConferenceNotFoundException extends RuntimeException {
    public ConferenceNotFoundException(String conferenceId) {
        super("Conference not found: " + conferenceId);
    }
}
