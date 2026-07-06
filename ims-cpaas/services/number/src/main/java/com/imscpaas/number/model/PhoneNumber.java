package com.imscpaas.number.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "phone_numbers", indexes = {
    @Index(name = "idx_phone_numbers_tenant", columnList = "tenantId"),
    @Index(name = "idx_phone_numbers_org", columnList = "organizationId"),
    @Index(name = "idx_phone_numbers_number", columnList = "phoneNumber"),
    @Index(name = "idx_phone_numbers_status", columnList = "status"),
    @Index(name = "idx_phone_numbers_tenant_status", columnList = "tenantId,status"),
    @Index(name = "idx_phone_numbers_country", columnList = "countryCode"),
    @Index(name = "idx_phone_numbers_region", columnList = "region")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhoneNumber {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String organizationId;

    @Column(name = "phone_number", nullable = false, unique = true, length = 20)
    private String phoneNumber;

    @Column(length = 20)
    private String formattedNumber;

    @Column(length = 10)
    private String countryCode;

    @Column(length = 10)
    private String region;

    @Column(length = 10)
    private String locality;

    @Column(length = 50)
    private String carrier;

    @Column(length = 50)
    private String numberType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NumberStatus status;

    @ElementCollection(targetClass = NumberCapability.class)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "phone_number_capabilities",
        joinColumns = @JoinColumn(name = "phone_number_id"),
        indexes = @Index(name = "idx_pnc_number_id", columnList = "phone_number_id"))
    @Column(name = "capability", length = 10)
    @Builder.Default
    private Set<NumberCapability> capabilities = new HashSet<>();

    @Column(precision = 10, scale = 4)
    private BigDecimal monthlyPrice;

    @Column(precision = 10, scale = 4)
    private BigDecimal setupPrice;

    @Column(length = 3)
    private String currency;

    @Column(length = 100)
    private String provider;

    @Column(length = 100)
    private String providerReference;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column
    private Boolean smsEnabled;

    @Column
    private Boolean voiceEnabled;

    @Column
    private Boolean mmsEnabled;

    @Column(name = "is_toll_free")
    private Boolean tollFree;

    @Column(name = "auto_renew")
    @Builder.Default
    private Boolean autoRenew = true;

    @Column(name = "billing_group")
    private String billingGroup;

    @Column(name = "activation_date")
    private Instant activationDate;

    @Column(name = "expiration_date")
    private Instant expirationDate;

    @Column(name = "last_renewed_date")
    private Instant lastRenewedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreatedDate
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @LastModifiedDate
    private Instant updatedAt;

    @Version
    private Long version;
}
