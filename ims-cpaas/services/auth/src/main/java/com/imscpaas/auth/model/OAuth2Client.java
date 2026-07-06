package com.imscpaas.auth.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "oauth2_clients", indexes = {
    @Index(name = "idx_oauth2_clients_client_id", columnList = "clientId"),
    @Index(name = "idx_oauth2_clients_enabled", columnList = "enabled")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class OAuth2Client {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "client_id", nullable = false, unique = true, length = 100)
    private String clientId;

    @Column(name = "client_secret", length = 255)
    private String clientSecret;

    @Column(name = "client_name", nullable = false, length = 100)
    private String clientName;

    @Column(name = "client_description", length = 500)
    private String clientDescription;

    @Column(name = "client_logo_uri", length = 500)
    private String clientLogoUri;

    @Column(name = "redirect_uris", nullable = false, length = 2000)
    @Builder.Default
    private String redirectUris = "";

    @Column(name = "post_logout_redirect_uris", length = 2000)
    @Builder.Default
    private String postLogoutRedirectUris = "";

    @Column(nullable = false, length = 1000)
    @Builder.Default
    private String scopes = "openid,profile,email";

    @Column(name = "authorization_grant_types", nullable = false, length = 500)
    @Builder.Default
    private String authorizationGrantTypes = "authorization_code,client_credentials,refresh_token";

    @Column(name = "client_authentication_methods", nullable = false, length = 500)
    @Builder.Default
    private String clientAuthenticationMethods = "client_secret_basic,client_secret_post";

    @Column(name = "client_settings", columnDefinition = "JSONB")
    @Builder.Default
    private String clientSettings = "{}";

    @Column(name = "token_settings", columnDefinition = "JSONB")
    @Builder.Default
    private String tokenSettings = "{}";

    @Column(nullable = false)
    @Builder.Default
    private Boolean enabled = true;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public String[] getRedirectUriArray() {
        if (redirectUris == null || redirectUris.isBlank()) return new String[0];
        return redirectUris.split(",");
    }

    public String[] getScopeArray() {
        if (scopes == null || scopes.isBlank()) return new String[]{"openid"};
        return scopes.split(",");
    }

    public String[] getGrantTypeArray() {
        if (authorizationGrantTypes == null || authorizationGrantTypes.isBlank()) return new String[]{"authorization_code"};
        return authorizationGrantTypes.split(",");
    }

    public String[] getAuthMethodArray() {
        if (clientAuthenticationMethods == null || clientAuthenticationMethods.isBlank()) return new String[]{"client_secret_basic"};
        return clientAuthenticationMethods.split(",");
    }
}
