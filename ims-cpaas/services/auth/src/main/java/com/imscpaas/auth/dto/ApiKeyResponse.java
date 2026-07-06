package com.imscpaas.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyResponse {

    private UUID id;
    private String name;
    private String description;
    private String prefix;
    private String apiKey;
    private Set<String> permissions;
    private Set<String> allowedIps;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant lastUsedAt;
    private boolean enabled;
    private boolean expired;
}
