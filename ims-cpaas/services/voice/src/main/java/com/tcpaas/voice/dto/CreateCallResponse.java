package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCallResponse {
    private String callId;
    private String status;
    private String sessionId;
    private String sipTrunkId;
    private Instant createdAt;
    private String message;
}
