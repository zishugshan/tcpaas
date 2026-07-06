package com.imscpaas.auth.controller;

import com.imscpaas.auth.dto.*;
import com.imscpaas.auth.exception.AuthException;
import com.imscpaas.auth.model.User;
import com.imscpaas.auth.repository.UserRepository;
import com.imscpaas.auth.service.ApiKeyService;
import com.imscpaas.auth.service.AuthService;
import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and authorization endpoints")
@Timed("auth.controller")
public class AuthController {

    private final AuthService authService;
    private final ApiKeyService apiKeyService;
    private final UserRepository userRepository;

    @PostMapping("/login")
    @Operation(summary = "Authenticate user", description = "Authenticates user credentials and returns JWT tokens")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Authentication successful",
            content = @Content(schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "401", description = "Invalid credentials"),
        @ApiResponse(responseCode = "403", description = "Account locked or disabled")
    })
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        request.setIpAddress(httpRequest.getRemoteAddr());
        request.setUserAgent(httpRequest.getHeader("User-Agent"));

        AuthResponse response = authService.login(request);
        return ResponseEntity.ok()
            .header("Authorization", "Bearer " + response.getAccessToken())
            .body(response);
    }

    @PostMapping("/register")
    @Operation(summary = "Register new user", description = "Creates a new user account and returns JWT tokens")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "User registered successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid registration data"),
        @ApiResponse(responseCode = "409", description = "Email already registered")
    })
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        request.setIpAddress(httpRequest.getRemoteAddr());
        request.setUserAgent(httpRequest.getHeader("User-Agent"));

        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .header("Authorization", "Bearer " + response.getAccessToken())
            .body(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout user", description = "Invalidates current tokens")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<Void> logout(
            @RequestHeader("Authorization") String authorization,
            @RequestBody(required = false) RefreshRequest refreshRequest,
            HttpServletRequest httpRequest) {

        String token = authorization != null && authorization.startsWith("Bearer ")
            ? authorization.substring(7) : null;

        String refreshToken = refreshRequest != null ? refreshRequest.getRefreshToken() : null;

        authService.logout(token, refreshToken, httpRequest.getRemoteAddr(),
            httpRequest.getHeader("User-Agent"));

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token", description = "Obtains a new access token using a refresh token")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        AuthResponse response = authService.refreshAccessToken(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset", description = "Sends password reset link to email")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password", description = "Resets password using reset token")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user", description = "Returns the currently authenticated user's details")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<UserResponse> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw AuthException.unauthorized();
        }
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
            .orElseThrow(AuthException::userNotFound);
        return ResponseEntity.ok(toUserResponse(user));
    }

    @PostMapping("/api-keys")
    @Operation(summary = "Create API key", description = "Creates a new API key for the authenticated user")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<ApiKeyResponse> createApiKey(
            Authentication authentication,
            @Valid @RequestBody ApiKeyRequest request) {

        User user = getAuthenticatedUser(authentication);
        ApiKeyResponse response = apiKeyService.createApiKey(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api-keys")
    @Operation(summary = "List API keys", description = "Lists all API keys for the authenticated user")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<List<ApiKeyResponse>> getApiKeys(Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        List<ApiKeyResponse> keys = apiKeyService.getUserApiKeys(user.getId());
        return ResponseEntity.ok(keys);
    }

    @DeleteMapping("/api-keys/{id}")
    @Operation(summary = "Delete API key", description = "Deletes a specific API key")
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<Void> deleteApiKey(
            Authentication authentication,
            @Parameter(description = "API key ID") @PathVariable UUID id) {

        User user = getAuthenticatedUser(authentication);
        apiKeyService.deleteApiKey(id, user.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate token", description = "Validates a JWT token and returns its claims")
    public ResponseEntity<ValidateTokenResponse> validateToken(@Valid @RequestBody ValidateTokenRequest request) {
        ValidateTokenResponse response = authService.validateToken(request);
        return ResponseEntity.ok(response);
    }

    private User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw AuthException.unauthorized();
        }
        String email = authentication.getName();
        return userRepository.findByEmail(email)
            .orElseThrow(AuthException::userNotFound);
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getFirstName(),
            user.getLastName(),
            user.getRoles(),
            user.getEnabled(),
            user.getEmailVerified(),
            user.getTenantId(),
            user.getOrganizationId(),
            user.getLastLoginAt(),
            user.getCreatedAt()
        );
    }

    public record UserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        java.util.Set<String> roles,
        boolean enabled,
        boolean emailVerified,
        String tenantId,
        String organizationId,
        Instant lastLoginAt,
        Instant createdAt
    ) {}
}
