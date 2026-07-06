package com.imscpaas.auth.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class AuditEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String eventType;
    private UUID userId;
    private String email;
    private String action;
    private String resource;
    private String resourceId;
    private String ipAddress;
    private String userAgent;
    private String tenantId;
    private String organizationId;
    private String correlationId;
    private boolean success;
    private String failureReason;
    private Map<String, Object> details;
    private Instant timestamp;

    public static AuditEventBuilder builder() {
        return new AuditEventBuilder()
            .id(UUID.randomUUID().toString())
            .timestamp(Instant.now());
    }

    public String toKafkaMessage() {
        return String.format("AuditEvent{id='%s', type='%s', userId=%s, action='%s', success=%s, timestamp=%s}",
            id, eventType, userId, action, success, timestamp);
    }
}
