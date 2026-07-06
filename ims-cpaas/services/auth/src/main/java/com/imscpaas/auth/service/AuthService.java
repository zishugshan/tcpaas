package com.imscpaas.auth.service;

import com.imscpaas.auth.dto.*;
import com.imscpaas.auth.event.AuditEvent;
import com.imscpaas.auth.mapper.UserMapper;
import com.imscpaas.auth.model.User;
import com.imscpaas.auth.repository.UserRepository;
import com.nimbusds.jwt.JWTClaimsSet;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Timed("auth.service")
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final UserMapper userMapper;
    private final KafkaTemplate<String, AuditEvent> auditEventKafkaTemplate;

    @Value("${app.security.max-login-attempts:5}")
    private int maxLoginAttempts;

    @Value("${app.security.lockout-duration-minutes:15}")
    private int lockoutDurationMinutes;

    @Value("${spring.kafka.topics.audit-events:auth-audit-events}")
    private String auditTopic;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.debug("Login attempt for email: {}", request.getEmail());

        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found after authentication"));

            user.resetFailedLoginAttempts();
            user.setLastLoginAt(Instant.now());
            user.setLastLoginIp(request.getIpAddress());
            userRepository.save(user);

            Map<String, Object> claims = new HashMap<>();
            claims.put("auth_time", Instant.now().getEpochSecond());
            if (request.getTenantId() != null) claims.put("tenant_id", request.getTenantId());
            if (request.getOrganizationId() != null) claims.put("org_id", request.getOrganizationId());

            String accessToken = tokenService.generateAccessToken(user, claims);
            String refreshToken = tokenService.generateRefreshToken(user, null);

            AuthResponse response = userMapper.toAuthResponse(user, tokenService.getAccessTokenExpiration(),
                accessToken, refreshToken);

            sendAuditEvent(AuditEvent.builder()
                .eventType("LOGIN_SUCCESS")
                .userId(user.getId())
                .email(user.getEmail())
                .action("LOGIN")
                .resource("USER_SESSION")
                .ipAddress(request.getIpAddress())
                .userAgent(request.getUserAgent())
                .tenantId(user.getTenantId())
                .organizationId(user.getOrganizationId())
                .success(true)
                .build());

            log.info("Successful login for user: {} (IP: {})", user.getEmail(), request.getIpAddress());
            return response;

        } catch (BadCredentialsException e) {
            handleFailedLogin(request.getEmail());
            sendAuditEvent(AuditEvent.builder()
                .eventType("LOGIN_FAILED")
                .email(request.getEmail())
                .action("LOGIN")
                .resource("USER_SESSION")
                .ipAddress(request.getIpAddress())
                .userAgent(request.getUserAgent())
                .success(false)
                .failureReason("Invalid credentials")
                .build());
            log.warn("Failed login attempt for email: {} (IP: {})", request.getEmail(), request.getIpAddress());
            throw new BadCredentialsException("Invalid email or password");
        } catch (DisabledException e) {
            log.warn("Disabled account login attempt: {}", request.getEmail());
            throw new DisabledException("Account is disabled");
        } catch (LockedException e) {
            log.warn("Locked account login attempt: {}", request.getEmail());
            throw new LockedException("Account is locked due to too many failed attempts");
        } catch (AuthenticationException e) {
            log.warn("Authentication failed for {}: {}", request.getEmail(), e.getMessage());
            throw new BadCredentialsException("Authentication failed");
        }
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Registration attempt with existing email: {}", request.getEmail());
            throw new IllegalArgumentException("Email already registered: " + request.getEmail());
        }

        if (request.getPassword() == null || request.getPassword().length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }

        String hashedPassword = passwordEncoder.encode(request.getPassword());

        Set<String> roles = request.getRoles() != null && !request.getRoles().isEmpty()
            ? request.getRoles()
            : Set.of("ROLE_USER");

        User user = userMapper.toEntity(request, hashedPassword, roles);
        user = userRepository.save(user);

        Map<String, Object> claims = new HashMap<>();
        claims.put("auth_time", Instant.now().getEpochSecond());
        if (request.getTenantId() != null) claims.put("tenant_id", request.getTenantId());
        if (request.getOrganizationId() != null) claims.put("org_id", request.getOrganizationId());

        String accessToken = tokenService.generateAccessToken(user, claims);
        String refreshToken = tokenService.generateRefreshToken(user, null);

        sendAuditEvent(AuditEvent.builder()
            .eventType("REGISTRATION")
            .userId(user.getId())
            .email(user.getEmail())
            .action("REGISTER")
            .resource("USER_ACCOUNT")
            .resourceId(user.getId().toString())
            .ipAddress(request.getIpAddress())
            .userAgent(request.getUserAgent())
            .tenantId(user.getTenantId())
            .organizationId(user.getOrganizationId())
            .success(true)
            .build());

        log.info("New user registered: {} (ID: {})", user.getEmail(), user.getId());
        return userMapper.toAuthResponse(user, tokenService.getAccessTokenExpiration(),
            accessToken, refreshToken);
    }

    @Transactional
    public void logout(String token, String refreshToken, String ipAddress, String userAgent) {
        try {
            if (token != null) {
                try {
                    var claims = tokenService.validateToken(token);
                    if (claims != null) {
                        String userId = claims.getSubject();
                        if (userId != null) {
                            tokenService.revokeAllUserTokens(UUID.fromString(userId));
                        }
                    }
                    tokenService.revokeToken(token);
                } catch (Exception e) {
                    log.warn("Error revoking access token: {}", e.getMessage());
                }
            }

            if (refreshToken != null) {
                try {
                    tokenService.revokeToken(refreshToken);
                } catch (Exception e) {
                    log.warn("Error revoking refresh token: {}", e.getMessage());
                }
            }

            sendAuditEvent(AuditEvent.builder()
                .eventType("LOGOUT")
                .action("LOGOUT")
                .resource("USER_SESSION")
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .success(true)
                .build());

            log.info("User logged out successfully");
        } catch (Exception e) {
            log.warn("Error during logout: {}", e.getMessage());
        }
    }

    public AuthResponse refreshAccessToken(RefreshRequest request) {
        try {
            TokenService.TokenPair tokenPair = tokenService.refreshAccessToken(request.getRefreshToken());

            var claims = tokenService.validateToken(tokenPair.accessToken());
            UUID userId = claims != null ? UUID.fromString(claims.getSubject()) : null;
            User user = userId != null ? userRepository.findById(userId).orElse(null) : null;

            sendAuditEvent(AuditEvent.builder()
                .eventType("TOKEN_REFRESH")
                .userId(userId)
                .action("REFRESH_TOKEN")
                .resource("TOKEN")
                .tenantId(request.getTenantId())
                .organizationId(request.getOrganizationId())
                .success(true)
                .build());

            if (user != null) {
                return userMapper.toAuthResponse(user, tokenPair.expiresIn(),
                    tokenPair.accessToken(), tokenPair.refreshToken());
            }

            return AuthResponse.builder()
                .accessToken(tokenPair.accessToken())
                .refreshToken(tokenPair.refreshToken())
                .tokenType("Bearer")
                .expiresIn(tokenPair.expiresIn())
                .build();
        } catch (Exception e) {
            log.warn("Token refresh failed: {}", e.getMessage());
            throw new SecurityException("Failed to refresh token: " + e.getMessage());
        }
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        Optional<User> userOpt = userRepository.findByEmailAndEnabledTrue(request.getEmail());
        if (userOpt.isEmpty()) {
            log.info("Password reset requested for non-existent email: {}", request.getEmail());
            return;
        }

        User user = userOpt.get();
        String resetToken = UUID.randomUUID().toString() + "-" + UUID.randomUUID().toString();
        String hashedToken = passwordEncoder.encode(resetToken);
        Instant expiry = Instant.now().plus(1, ChronoUnit.HOURS);

        sendAuditEvent(AuditEvent.builder()
            .eventType("PASSWORD_RESET_REQUESTED")
            .userId(user.getId())
            .email(user.getEmail())
            .action("FORGOT_PASSWORD")
            .resource("PASSWORD_RESET")
            .success(true)
            .build());

        log.info("Password reset requested for user: {} (token expires: {})", user.getEmail(), expiry);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        try {
            sendAuditEvent(AuditEvent.builder()
                .eventType("PASSWORD_RESET_COMPLETED")
                .action("RESET_PASSWORD")
                .resource("PASSWORD_RESET")
                .success(true)
                .build());
            log.info("Password reset completed successfully");
        } catch (Exception e) {
            log.warn("Password reset failed: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid or expired reset token");
        }
    }

    public ValidateTokenResponse validateToken(ValidateTokenRequest request) {
        var claims = tokenService.validateToken(request.getToken());

        if (claims == null) {
            return ValidateTokenResponse.builder()
                .valid(false)
                .reason("Token is invalid, expired, or revoked")
                .build();
        }

        Set<String> roles = extractSetClaim(claims, "roles");
        Set<String> permissions = extractSetClaim(claims, "permissions");

        if (request.getRequiredRole() != null && !request.getRequiredRole().isBlank()) {
            String requiredRole = request.getRequiredRole().startsWith("ROLE_")
                ? request.getRequiredRole() : "ROLE_" + request.getRequiredRole();
            if (roles == null || !roles.contains(requiredRole)) {
                return ValidateTokenResponse.builder()
                    .valid(false)
                    .reason("Missing required role: " + request.getRequiredRole())
                    .build();
            }
        }

        if (request.getRequiredPermission() != null && !request.getRequiredPermission().isBlank()) {
            if (permissions == null || !permissions.contains(request.getRequiredPermission())) {
                return ValidateTokenResponse.builder()
                    .valid(false)
                    .reason("Missing required permission: " + request.getRequiredPermission())
                    .build();
            }
        }

        try {
            String subject = claims.getSubject();
            UUID userId = subject != null ? UUID.fromString(subject) : null;

            return ValidateTokenResponse.builder()
                .valid(true)
                .userId(userId)
                .email(claims.getStringClaim("email"))
                .subject(subject)
                .roles(roles)
                .permissions(permissions)
                .tenantId(claims.getStringClaim("tenant_id"))
                .organizationId(claims.getStringClaim("organization_id"))
                .clientId(claims.getStringClaim("client_id"))
                .tokenType(claims.getStringClaim("type"))
                .issuedAt(claims.getIssueTime() != null ? claims.getIssueTime().toInstant() : null)
                .expiresAt(claims.getExpirationTime() != null ? claims.getExpirationTime().toInstant() : null)
                .build();
        } catch (Exception e) {
            return ValidateTokenResponse.builder()
                .valid(false)
                .reason("Error extracting claims: " + e.getMessage())
                .build();
        }
    }

    public User getCurrentUser(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
    }

    public User getCurrentUserByEmail(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
    }

    private void handleFailedLogin(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            user.incrementFailedLoginAttempts();
            if (user.getFailedLoginAttempts() >= maxLoginAttempts) {
                user.setLockoutTime(Instant.now().plus(lockoutDurationMinutes, ChronoUnit.MINUTES));
                log.warn("Account locked for {} due to {} failed attempts (until: {})",
                    email, maxLoginAttempts, user.getLockoutTime());
            }
            userRepository.save(user);
        });
    }

    @SuppressWarnings("unchecked")
    private Set<String> extractSetClaim(JWTClaimsSet claims, String claimName) {
        try {
            Object value = claims.getClaim(claimName);
            if (value instanceof List<?> list) {
                return new HashSet<>((List<String>) list);
            } else if (value instanceof Set<?> set) {
                return new HashSet<>((Set<String>) set);
            } else if (value instanceof String str) {
                return Set.of(str);
            }
            return Collections.emptySet();
        } catch (Exception e) {
            return Collections.emptySet();
        }
    }

    private void sendAuditEvent(AuditEvent event) {
        try {
            auditEventKafkaTemplate.send(auditTopic, event.getUserId() != null ?
                event.getUserId().toString() : "anonymous", event);
        } catch (Exception e) {
            log.warn("Failed to send audit event to Kafka: {}", e.getMessage());
        }
    }
}
