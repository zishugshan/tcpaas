package com.imscpaas.auth.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "api_keys", indexes = {
    @Index(name = "idx_api_keys_key_hash", columnList = "keyHash"),
    @Index(name = "idx_api_keys_user_id", columnList = "userId"),
    @Index(name = "idx_api_keys_enabled", columnList = "enabled"),
    @Index(name = "idx_api_keys_expires_at", columnList = "expiresAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class ApiKey {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "key_hash", nullable = false, length = 255)
    private String keyHash;

    @Column(nullable = false, length = 10)
    private String prefix;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(columnDefinition = "TEXT[]")
    @Builder.Default
    private Set<String> permissions = new HashSet<>();

    @Column(name = "allowed_ips", columnDefinition = "VARCHAR[]")
    @Builder.Default
    private Set<String> allowedIps = new HashSet<>();

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(nullable = false)
    @Builder.Default
    private Boolean enabled = true;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (permissions == null) permissions = new HashSet<>();
        if (allowedIps == null) allowedIps = new HashSet<>();
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    public void markUsed() {
        this.lastUsedAt = Instant.now();
    }
}
