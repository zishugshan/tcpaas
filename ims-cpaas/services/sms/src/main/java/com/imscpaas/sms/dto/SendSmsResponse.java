package com.imscpaas.sms.dto;

import com.imscpaas.sms.model.MessageStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendSmsResponse {

    private UUID messageId;
    private String correlationId;
    private MessageStatus status;
    private int segmentCount;
    private BigDecimal cost;
    private String currency;
    private String providerName;
    private Instant createdAt;
}
