package com.imscpaas.number.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "number_orders", indexes = {
    @Index(name = "idx_number_orders_tenant", columnList = "tenantId"),
    @Index(name = "idx_number_orders_org", columnList = "organizationId"),
    @Index(name = "idx_number_orders_status", columnList = "status"),
    @Index(name = "idx_number_orders_tenant_status", columnList = "tenantId,status")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NumberOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String organizationId;

    @Column(nullable = false, unique = true, length = 100)
    private String orderReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private OrderStatus status;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "success_count")
    private Integer successCount;

    @Column(name = "failure_count")
    private Integer failureCount;

    @Column(precision = 12, scale = 4)
    private BigDecimal totalCost;

    @Column(length = 3)
    private String currency;

    @Column(length = 10)
    private String countryCode;

    @Column(length = 10)
    private String region;

    @Column(length = 50)
    private String numberType;

    @ElementCollection
    @CollectionTable(name = "number_order_numbers",
        joinColumns = @JoinColumn(name = "order_id"),
        indexes = @Index(name = "idx_non_order_id", columnList = "order_id"))
    @Column(name = "phone_number", length = 20)
    @Builder.Default
    private List<String> phoneNumbers = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "number_order_capabilities",
        joinColumns = @JoinColumn(name = "order_id"),
        indexes = @Index(name = "idx_noc_order_id", columnList = "order_id"))
    @Column(name = "capability", length = 10)
    @Builder.Default
    private List<String> requestedCapabilities = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreatedDate
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @LastModifiedDate
    private Instant updatedAt;

    @Version
    private Long version;
}
