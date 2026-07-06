package com.imscpaas.auth.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@RedisHash("refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class RefreshToken implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    @Indexed
    private String tokenJti;

    @Indexed
    private UUID userId;

    @Indexed
    private String clientId;

    private String tokenValue;

    private String subject;

    private Instant issuedAt;

    private Instant expiresAt;

    @Builder.Default
    private boolean revoked = false;

    private String tenantId;

    private String organizationId;

    @TimeToLive
    public Long getTimeToLive() {
        if (expiresAt == null) return 604800L;
        long ttl = java.time.Duration.between(Instant.now(), expiresAt).getSeconds();
        return Math.max(ttl, 0L);
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    public boolean isValid() {
        return !revoked && !isExpired();
    }
}
