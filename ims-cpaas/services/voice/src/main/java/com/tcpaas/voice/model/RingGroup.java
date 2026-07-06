package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ring_groups", indexes = {
        @Index(name = "idx_rg_tenant", columnList = "tenantId"),
        @Index(name = "idx_rg_name", columnList = "name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RingGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String ringGroupId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String orgId;

    @Column(nullable = false)
    private String projectId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private String strategy;

    @Column
    private Integer ringTimeoutSeconds;

    @Column(columnDefinition = "jsonb", nullable = false)
    private String members;

    private String extension;

    private Boolean enabled;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (ringGroupId == null) {
            ringGroupId = "RG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (strategy == null) strategy = "SEQUENTIAL";
        if (ringTimeoutSeconds == null) ringTimeoutSeconds = 20;
        if (enabled == null) enabled = true;
    }
}
