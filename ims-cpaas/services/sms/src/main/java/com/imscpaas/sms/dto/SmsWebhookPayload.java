package com.imscpaas.sms.dto;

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
public class SmsWebhookPayload {

    private String messageId;
    private String correlationId;
    private String from;
    private String to;
    private String body;
    private String status;
    private String statusReason;
    private String errorCode;
    private String providerMessageId;
    private Instant sentAt;
    private Instant deliveredAt;
    private Instant timestamp;
    private Map<String, Object> metadata;
}
