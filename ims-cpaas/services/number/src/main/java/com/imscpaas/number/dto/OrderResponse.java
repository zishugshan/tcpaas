package com.imscpaas.number.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private UUID id;
    private String tenantId;
    private String organizationId;
    private String orderReference;
    private String status;
    private Integer quantity;
    private Integer successCount;
    private Integer failureCount;
    private BigDecimal totalCost;
    private String currency;
    private String countryCode;
    private String region;
    private String numberType;
    private List<String> phoneNumbers;
    private List<String> requestedCapabilities;
    private String notes;
    private String createdBy;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
