package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ivr_flows", indexes = {
        @Index(name = "idx_ivr_tenant", columnList = "tenantId"),
        @Index(name = "idx_ivr_name", columnList = "name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IvrFlow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String flowId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String orgId;

    @Column(nullable = false)
    private String projectId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(columnDefinition = "TEXT")
    private String greetingMessage;

    private String greetingAudioUrl;

    @Column(columnDefinition = "TEXT")
    private String fallbackMessage;

    @Column(columnDefinition = "jsonb", nullable = false)
    private String menuOptions;

    @Column
    private Integer timeoutSeconds;

    @Column
    private Integer maxAttempts;

    @Column
    private Boolean enabled;

    @Column
    private Boolean defaultFlow;

    @Column(columnDefinition = "jsonb")
    private String flowDefinition;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (flowId == null) {
            flowId = "IVR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (timeoutSeconds == null) timeoutSeconds = 5;
        if (maxAttempts == null) maxAttempts = 3;
        if (enabled == null) enabled = true;
        if (defaultFlow == null) defaultFlow = false;
    }
}
