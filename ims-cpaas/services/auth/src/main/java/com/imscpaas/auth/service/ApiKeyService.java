package com.imscpaas.auth.service;

import com.imscpaas.auth.dto.ApiKeyRequest;
import com.imscpaas.auth.dto.ApiKeyResponse;
import com.imscpaas.auth.model.ApiKey;
import com.imscpaas.auth.repository.ApiKeyRepository;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Timed("auth.apikey")
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.api-key.prefix-length:8}")
    private int prefixLength;

    @Value("${app.api-key.secret-length:40}")
    private int secretLength;

    @Value("${app.api-key.expiration-days:365}")
    private int defaultExpirationDays;

    private static final String API_KEY_PREFIX = "ims_";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final char[] ALPHANUMERIC = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();

    @Transactional
    @CacheEvict(value = "apiKeys", allEntries = true)
    public ApiKeyResponse createApiKey(UUID userId, ApiKeyRequest request) {
        if (apiKeyRepository.existsByUserIdAndName(userId, request.getName())) {
            throw new IllegalArgumentException("API key with name '" + request.getName() + "' already exists");
        }

        String prefix = generatePrefix();
        String secret = generateSecret();
        String rawApiKey = API_KEY_PREFIX + prefix + "_" + secret;
        String keyHash = hashApiKey(rawApiKey);

        Instant expiresAt = null;
        int expirationDays = request.getExpirationDays() != null ? request.getExpirationDays() : defaultExpirationDays;
        if (expirationDays > 0) {
            expiresAt = Instant.now().plus(expirationDays, ChronoUnit.DAYS);
        }

        ApiKey apiKey = ApiKey.builder()
            .keyHash(keyHash)
            .prefix(prefix)
            .name(request.getName())
            .description(request.getDescription())
            .userId(userId)
            .permissions(request.getPermissions() != null ? request.getPermissions() : new HashSet<>())
            .allowedIps(request.getAllowedIps() != null ? request.getAllowedIps() : new HashSet<>())
            .expiresAt(expiresAt)
            .enabled(true)
            .build();

        apiKey = apiKeyRepository.save(apiKey);

        log.info("API key created for user {}: {} (expires: {})", userId, request.getName(), expiresAt);

        return ApiKeyResponse.builder()
            .id(apiKey.getId())
            .name(apiKey.getName())
            .description(apiKey.getDescription())
            .prefix(apiKey.getPrefix())
            .apiKey(rawApiKey)
            .permissions(apiKey.getPermissions())
            .allowedIps(apiKey.getAllowedIps())
            .expiresAt(apiKey.getExpiresAt())
            .createdAt(apiKey.getCreatedAt())
            .lastUsedAt(apiKey.getLastUsedAt())
            .enabled(apiKey.getEnabled())
            .expired(false)
            .build();
    }

    @Cacheable(value = "apiKeys", key = "#apiKey")
    public ApiKey validateApiKey(String apiKey) {
        String keyHash = hashApiKey(apiKey);
        Optional<ApiKey> keyOpt = apiKeyRepository.findByKeyHashAndEnabledTrue(keyHash);

        if (keyOpt.isEmpty()) {
            log.warn("Invalid API key attempt");
            return null;
        }

        ApiKey key = keyOpt.get();

        if (key.isExpired()) {
            log.warn("Expired API key used: {} (expired: {})", key.getId(), key.getExpiresAt());
            return null;
        }

        key.markUsed();
        apiKeyRepository.updateLastUsed(key.getId(), Instant.now());

        return key;
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> getUserApiKeys(UUID userId) {
        return apiKeyRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    @CacheEvict(value = "apiKeys", allEntries = true)
    public void deleteApiKey(UUID id, UUID userId) {
        int deleted = apiKeyRepository.deleteByIdAndUserId(id, userId);
        if (deleted == 0) {
            throw new IllegalArgumentException("API key not found or does not belong to user");
        }
        log.info("API key {} deleted by user {}", id, userId);
    }

    @Transactional
    @CacheEvict(value = "apiKeys", allEntries = true)
    public void revokeApiKey(UUID id, UUID userId) {
        ApiKey key = apiKeyRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("API key not found: " + id));

        if (!key.getUserId().equals(userId)) {
            throw new SecurityException("API key does not belong to user");
        }

        apiKeyRepository.disableKey(id);
        log.info("API key {} revoked by user {}", id, userId);
    }

    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupExpiredKeys() {
        Instant now = Instant.now();
        int deleted = apiKeyRepository.deleteExpiredKeys(now);
        if (deleted > 0) {
            log.info("Cleaned up {} expired API keys", deleted);
        }
    }

    private String hashApiKey(String apiKey) {
        return passwordEncoder.encode(apiKey);
    }

    private String generatePrefix() {
        StringBuilder sb = new StringBuilder(prefixLength);
        for (int i = 0; i < prefixLength; i++) {
            sb.append(ALPHANUMERIC[SECURE_RANDOM.nextInt(ALPHANUMERIC.length)]);
        }
        return sb.toString();
    }

    private String generateSecret() {
        byte[] bytes = new byte[secretLength];
        SECURE_RANDOM.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(secretLength * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private ApiKeyResponse toResponse(ApiKey apiKey) {
        return ApiKeyResponse.builder()
            .id(apiKey.getId())
            .name(apiKey.getName())
            .description(apiKey.getDescription())
            .prefix(apiKey.getPrefix())
            .apiKey(null)
            .permissions(apiKey.getPermissions())
            .allowedIps(apiKey.getAllowedIps())
            .expiresAt(apiKey.getExpiresAt())
            .createdAt(apiKey.getCreatedAt())
            .lastUsedAt(apiKey.getLastUsedAt())
            .enabled(apiKey.getEnabled())
            .expired(apiKey.isExpired())
            .build();
    }
}
