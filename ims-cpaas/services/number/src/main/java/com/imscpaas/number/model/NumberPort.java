package com.imscpaas.number.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "number_ports", indexes = {
    @Index(name = "idx_number_ports_tenant", columnList = "tenantId"),
    @Index(name = "idx_number_ports_org", columnList = "organizationId"),
    @Index(name = "idx_number_ports_number", columnList = "phoneNumber"),
    @Index(name = "idx_number_ports_status", columnList = "portStatus"),
    @Index(name = "idx_number_ports_type", columnList = "portType")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NumberPort {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String organizationId;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "port_type", nullable = false, length = 10)
    private String portType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PortStatus portStatus;

    @Column(length = 100)
    private String losingCarrier;

    @Column(length = 100)
    private String gainingCarrier;

    @Column(length = 100)
    private String accountNumber;

    @Column(length = 100)
    private String pin;

    @Column(name = "authorized_name", length = 200)
    private String authorizedName;

    @Column(name = "service_address", columnDefinition = "TEXT")
    private String serviceAddress;

    @Column(name = "btl", columnDefinition = "TEXT")
    private String btl;

    @Column(name = "requested_port_date")
    private LocalDate requestedPortDate;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "completed_date")
    private LocalDate completedDate;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreatedDate
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @LastModifiedDate
    private Instant updatedAt;

    @Version
    private Long version;
}
