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
public class ValidateTokenResponse {

    private boolean valid;
    private UUID userId;
    private String email;
    private String subject;
    private Set<String> roles;
    private Set<String> permissions;
    private String tenantId;
    private String organizationId;
    private String clientId;
    private String tokenType;
    private Instant issuedAt;
    private Instant expiresAt;
    private String reason;
}
