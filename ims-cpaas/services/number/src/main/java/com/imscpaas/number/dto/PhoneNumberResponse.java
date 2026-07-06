package com.imscpaas.number.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneNumberResponse {
    private UUID id;
    private String tenantId;
    private String organizationId;
    private String phoneNumber;
    private String formattedNumber;
    private String countryCode;
    private String region;
    private String locality;
    private String carrier;
    private String numberType;
    private String status;
    private Set<String> capabilities;
    private BigDecimal monthlyPrice;
    private BigDecimal setupPrice;
    private String currency;
    private String provider;
    private Boolean smsEnabled;
    private Boolean voiceEnabled;
    private Boolean mmsEnabled;
    private Boolean tollFree;
    private Boolean autoRenew;
    private String billingGroup;
    private Instant activationDate;
    private Instant expirationDate;
    private Instant createdAt;
    private Instant updatedAt;
}
