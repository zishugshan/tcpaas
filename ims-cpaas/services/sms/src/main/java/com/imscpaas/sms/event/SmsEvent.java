package com.imscpaas.sms.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsEvent {

    private String eventType;
    private UUID messageId;
    private String tenantId;
    private String organizationId;
    private String correlationId;
    private String toNumber;
    private String fromNumber;
    private String body;
    private String status;
    private String providerName;
    private String providerMessageId;
    private String statusReason;
    private String errorCode;
    private Instant timestamp;
    private Map<String, Object> metadata;
}
