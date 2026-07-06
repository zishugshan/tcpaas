package com.imscpaas.sms.dto;

import com.imscpaas.sms.model.MessageStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsMessageResponse {

    private UUID id;
    private String tenantId;
    private String organizationId;
    private String fromNumber;
    private String toNumber;
    private String body;
    private String bodyEncoding;
    private MessageStatus status;
    private String direction;
    private String messageType;
    private Integer segmentCount;
    private BigDecimal price;
    private BigDecimal cost;
    private String currency;
    private String providerName;
    private String providerMessageId;
    private String correlationId;
    private UUID campaignId;
    private Instant scheduleAt;
    private Instant sentAt;
    private Instant deliveredAt;
    private String statusReason;
    private String errorCode;
    private Integer retryCount;
    private String mccMnc;
    private String countryCode;
    private String operatorName;
    private Map<String, Object> metadata;
    private Instant createdAt;
    private Instant updatedAt;
}
