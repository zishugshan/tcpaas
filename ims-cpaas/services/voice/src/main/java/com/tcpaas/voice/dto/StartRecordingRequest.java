package com.tcpaas.voice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartRecordingRequest {
    @NotBlank(message = "callId is required")
    private String callId;

    private String recordingType;

    private Boolean stereo;

    private String format;

    private String recordingWebhookUrl;
}
