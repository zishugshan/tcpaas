package com.tcpaas.voice.exception;

public class RecordingNotFoundException extends RuntimeException {
    public RecordingNotFoundException(String recordingId) {
        super("Recording not found: " + recordingId);
    }
}
