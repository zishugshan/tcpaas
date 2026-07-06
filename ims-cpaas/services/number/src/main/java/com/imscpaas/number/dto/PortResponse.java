package com.imscpaas.number.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PortResponse {
    private UUID id;
    private String tenantId;
    private String organizationId;
    private String phoneNumber;
    private String portType;
    private String portStatus;
    private String losingCarrier;
    private String gainingCarrier;
    private String authorizedName;
    private LocalDate requestedPortDate;
    private LocalDate scheduledDate;
    private LocalDate completedDate;
    private String rejectionReason;
    private String notes;
    private String createdBy;
    private Instant createdAt;
    private Instant updatedAt;
}
