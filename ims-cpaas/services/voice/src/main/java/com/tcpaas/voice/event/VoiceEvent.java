package com.tcpaas.voice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VoiceEvent {
    private String eventId;
    private String eventType;
    private String callId;
    private String tenantId;
    private String orgId;
    private String projectId;
    private String fromNumber;
    private String toNumber;
    private String previousStatus;
    private String currentStatus;
    private Map<String, Object> payload;
    private Instant timestamp;
    private String source;
}
