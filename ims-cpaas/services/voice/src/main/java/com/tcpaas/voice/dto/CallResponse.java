package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CallResponse {
    private String callId;
    private String tenantId;
    private String orgId;
    private String projectId;
    private String from;
    private String to;
    private String direction;
    private String status;
    private String sessionId;
    private String sipTrunkId;
    private String conferenceId;
    private String recordingId;
    private Duration duration;
    private BigDecimal cost;
    private String errorMessage;
    private Instant createdAt;
    private Instant answeredAt;
    private Instant endedAt;
}
