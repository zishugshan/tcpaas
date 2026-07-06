package com.imscpaas.sms.dto;

import com.imscpaas.sms.model.MessageStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryStatusResponse {

    private UUID messageId;
    private String correlationId;
    private String toNumber;
    private MessageStatus status;
    private String statusReason;
    private String errorCode;
    private Instant sentAt;
    private Instant deliveredAt;
    private Instant lastUpdated;
}
