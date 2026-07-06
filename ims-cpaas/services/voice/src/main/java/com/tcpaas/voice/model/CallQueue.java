package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "call_queues", indexes = {
        @Index(name = "idx_queue_tenant", columnList = "tenantId"),
        @Index(name = "idx_queue_name", columnList = "name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CallQueue {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String queueId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String orgId;

    @Column(nullable = false)
    private String projectId;

    @Column(nullable = false)
    private String name;

    private String description;

    private String strategy;

    @Column
    private Integer maxWaitTimeSeconds;

    @Column
    private Integer maxQueueSize;

    @Column
    private String musicOnHoldUrl;

    @Column(columnDefinition = "jsonb")
    private String agentIds;

    @Column(columnDefinition = "jsonb")
    private String skills;

    private Boolean enabled;

    @Column
    private String wrapUpTime;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (queueId == null) {
            queueId = "Q-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (strategy == null) strategy = "FIFO";
        if (maxWaitTimeSeconds == null) maxWaitTimeSeconds = 300;
        if (maxQueueSize == null) maxQueueSize = 100;
        if (enabled == null) enabled = true;
    }
}
