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
public class RecordingResponse {
    private String recordingId;
    private String callId;
    private String status;
    private String fileUrl;
    private String format;
    private Duration duration;
    private Long fileSizeBytes;
    private Instant startedAt;
    private Instant stoppedAt;
}
