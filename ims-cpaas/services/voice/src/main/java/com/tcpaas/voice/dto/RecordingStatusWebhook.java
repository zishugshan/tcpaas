package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordingStatusWebhook {
    private String recordingId;
    private String callId;
    private String recordingStatus;
    private String fileUrl;
    private String format;
    private Duration duration;
    private Long fileSizeBytes;
    private String errorMessage;
    private Instant timestamp;
    private String accountSid;
}
