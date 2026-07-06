package com.imscpaas.auth.controller;

import com.imscpaas.auth.model.OAuth2Client;
import com.imscpaas.auth.service.OAuth2Service;
import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/oauth2")
@RequiredArgsConstructor
@Tag(name = "OAuth2", description = "OAuth2 client management endpoints")
@Timed("auth.oauth2.controller")
public class OAuth2Controller {

    private final OAuth2Service oAuth2Service;

    @GetMapping("/clients")
    @Operation(summary = "List OAuth2 clients", description = "Returns all enabled OAuth2 client registrations")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<List<OAuth2ClientResponse>> getClients() {
        List<OAuth2Client> clients = oAuth2Service.getEnabledClients();
        List<OAuth2ClientResponse> responses = clients.stream()
            .map(this::toResponse)
            .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/clients/{id}")
    @Operation(summary = "Get OAuth2 client", description = "Returns details of a specific OAuth2 client")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<OAuth2ClientResponse> getClient(@PathVariable String id) {
        OAuth2Client client = oAuth2Service.findByClientId(id)
            .orElseThrow(() -> new IllegalArgumentException("OAuth2 client not found: " + id));
        return ResponseEntity.ok(toResponse(client));
    }

    @PostMapping("/clients")
    @Operation(summary = "Register OAuth2 client", description = "Registers a new OAuth2 client application")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<OAuth2ClientResponse> registerClient(@RequestBody CreateClientRequest request) {
        OAuth2Client client = OAuth2Client.builder()
            .clientId(request.clientId())
            .clientSecret(request.clientSecret())
            .clientName(request.clientName())
            .clientDescription(request.clientDescription())
            .clientLogoUri(request.clientLogoUri())
            .redirectUris(String.join(",", request.redirectUris() != null ? request.redirectUris() : List.of()))
            .scopes(String.join(",", request.scopes() != null ? request.scopes() : List.of("openid", "profile", "email")))
            .authorizationGrantTypes(String.join(",", request.grantTypes() != null ?
                request.grantTypes() : List.of("authorization_code", "refresh_token")))
            .clientAuthenticationMethods(String.join(",", request.authMethods() != null ?
                request.authMethods() : List.of("client_secret_basic")))
            .build();

        OAuth2Client saved = oAuth2Service.registerClient(client);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    @PutMapping("/clients/{id}")
    @Operation(summary = "Update OAuth2 client", description = "Updates an existing OAuth2 client registration")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<OAuth2ClientResponse> updateClient(
            @PathVariable String id,
            @RequestBody CreateClientRequest request) {

        OAuth2Client updated = OAuth2Client.builder()
            .clientName(request.clientName())
            .clientDescription(request.clientDescription())
            .clientLogoUri(request.clientLogoUri())
            .redirectUris(String.join(",", request.redirectUris() != null ? request.redirectUris() : List.of()))
            .scopes(String.join(",", request.scopes() != null ? request.scopes() : List.of()))
            .authorizationGrantTypes(String.join(",", request.grantTypes() != null ? request.grantTypes() : List.of()))
            .clientAuthenticationMethods(String.join(",", request.authMethods() != null ? request.authMethods() : List.of()))
            .build();

        OAuth2Client saved = oAuth2Service.updateClient(id, updated);
        return ResponseEntity.ok(toResponse(saved));
    }

    @DeleteMapping("/clients/{id}")
    @Operation(summary = "Disable OAuth2 client", description = "Disables an OAuth2 client registration")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<Void> disableClient(@PathVariable String id) {
        oAuth2Service.disableClient(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/clients/{id}/rotate-secret")
    @Operation(summary = "Rotate client secret", description = "Generates a new client secret")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<Void> rotateSecret(@PathVariable String id) {
        oAuth2Service.rotateClientSecret(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/.well-known/openid-configuration")
    @Operation(hidden = true)
    public ResponseEntity<Map<String, Object>> openIdConfiguration() {
        String issuer = "https://auth.imscpaas.com";
        return ResponseEntity.ok(Map.ofEntries(
            Map.entry("issuer", issuer),
            Map.entry("authorization_endpoint", issuer + "/oauth2/authorize"),
            Map.entry("token_endpoint", issuer + "/oauth2/token"),
            Map.entry("token_introspection_endpoint", issuer + "/oauth2/introspect"),
            Map.entry("token_revocation_endpoint", issuer + "/oauth2/revoke"),
            Map.entry("jwks_uri", issuer + "/oauth2/jwks"),
            Map.entry("userinfo_endpoint", issuer + "/oauth2/userinfo"),
            Map.entry("end_session_endpoint", issuer + "/oauth2/logout"),
            Map.entry("scopes_supported", List.of("openid", "profile", "email", "roles", "offline_access")),
            Map.entry("response_types_supported", List.of("code", "token", "id_token", "code token", "code id_token")),
            Map.entry("grant_types_supported", List.of("authorization_code", "client_credentials", "refresh_token")),
            Map.entry("subject_types_supported", List.of("public")),
            Map.entry("id_token_signing_alg_values_supported", List.of("RS256")),
            Map.entry("token_endpoint_auth_methods_supported", List.of("client_secret_basic", "client_secret_post")),
            Map.entry("claims_supported", List.of("sub", "iss", "aud", "exp", "iat", "email", "roles", "name"))
        ));
    }

    private OAuth2ClientResponse toResponse(OAuth2Client client) {
        return new OAuth2ClientResponse(
            client.getId(),
            client.getClientId(),
            client.getClientName(),
            client.getClientDescription(),
            client.getClientLogoUri(),
            client.getRedirectUriArray(),
            client.getScopeArray(),
            client.getGrantTypeArray(),
            client.getAuthMethodArray(),
            client.getEnabled(),
            client.getCreatedAt()
        );
    }

    public record OAuth2ClientResponse(
        String id,
        String clientId,
        String clientName,
        String clientDescription,
        String clientLogoUri,
        String[] redirectUris,
        String[] scopes,
        String[] grantTypes,
        String[] authMethods,
        boolean enabled,
        java.time.Instant createdAt
    ) {}

    public record CreateClientRequest(
        String clientId,
        String clientSecret,
        String clientName,
        String clientDescription,
        String clientLogoUri,
        List<String> redirectUris,
        List<String> scopes,
        List<String> grantTypes,
        List<String> authMethods
    ) {}
}
