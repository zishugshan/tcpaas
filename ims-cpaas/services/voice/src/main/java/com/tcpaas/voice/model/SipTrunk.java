package com.tcpaas.voice.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sip_trunks", indexes = {
        @Index(name = "idx_sip_tenant", columnList = "tenantId"),
        @Index(name = "idx_sip_name", columnList = "name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SipTrunk {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String trunkId;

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
    private String host;

    @Column(nullable = false)
    private Integer port;

    private String transport;

    private String username;

    private String password;

    private String sipDomain;

    private String outboundProxy;

    private Boolean register;

    @Column
    private Integer registrationExpirySeconds;

    @Column(columnDefinition = "TEXT")
    private String codecs;

    private Boolean enabled;

    @Column(columnDefinition = "jsonb")
    private String acl;

    @Column(columnDefinition = "jsonb")
    private String customSipHeaders;

    @Column
    private Integer maxConcurrentCalls;

    @Column(columnDefinition = "jsonb")
    private String dnisRouting;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        if (trunkId == null) {
            trunkId = "TRUNK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        if (port == null) port = 5060;
        if (transport == null) transport = "UDP";
        if (register == null) register = false;
        if (registrationExpirySeconds == null) registrationExpirySeconds = 3600;
        if (enabled == null) enabled = true;
        if (maxConcurrentCalls == null) maxConcurrentCalls = 100;
    }
}
