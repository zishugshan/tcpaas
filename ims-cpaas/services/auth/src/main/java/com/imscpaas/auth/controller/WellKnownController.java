package com.imscpaas.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class WellKnownController {

    @GetMapping("/.well-known/openid-configuration")
    public ResponseEntity<Map<String, Object>> openIdConfiguration() {
        String issuer = "http://localhost:8081";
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
}
