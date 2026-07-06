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
public class CallStatusWebhook {
    private String callId;
    private String from;
    private String to;
    private String direction;
    private String callStatus;
    private String sipTrunkId;
    private String sessionId;
    private Duration duration;
    private String errorMessage;
    private Instant timestamp;
    private String accountSid;
    private String apiVersion;
}
