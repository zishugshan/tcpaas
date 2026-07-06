package com.tcpaas.voice.service;

import com.tcpaas.voice.exception.RateLimitExceededException;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class VoiceRateLimiter {

    @Value("${voice.ratelimit.default-limit:100}")
    private int defaultLimit;

    @Value("${voice.ratelimit.default-period-seconds:1}")
    private int defaultPeriodSeconds;

    private final Map<String, RateLimiter> tenantRateLimiters = new ConcurrentHashMap<>();
    private RateLimiterRegistry registry;

    @PostConstruct
    public void init() {
        RateLimiterConfig defaultConfig = RateLimiterConfig.custom()
                .limitForPeriod(defaultLimit)
                .limitRefreshPeriod(Duration.ofSeconds(defaultPeriodSeconds))
                .timeoutDuration(Duration.ofMillis(100))
                .build();
        registry = RateLimiterRegistry.of(defaultConfig);
    }

    public void checkRateLimit(String tenantId) {
        RateLimiter rateLimiter = tenantRateLimiters.computeIfAbsent(tenantId, key -> {
            log.debug("Creating rate limiter for tenant: {} ({} req/{})",
                    key, defaultLimit, defaultPeriodSeconds + "s");
            return registry.rateLimiter(tenantId);
        });

        boolean allowed = rateLimiter.acquirePermission();
        if (!allowed) {
            log.warn("Rate limit exceeded for tenant: {}", tenantId);
            throw new RateLimitExceededException(
                    "Rate limit exceeded for tenant " + tenantId +
                            ". Limit: " + defaultLimit + " requests per " + defaultPeriodSeconds + "s");
        }
    }

    public void configureTenantLimit(String tenantId, int limit, int periodSeconds) {
        RateLimiterConfig config = RateLimiterConfig.custom()
                .limitForPeriod(limit)
                .limitRefreshPeriod(Duration.ofSeconds(periodSeconds))
                .timeoutDuration(Duration.ofMillis(100))
                .build();
        RateLimiter rateLimiter = registry.rateLimiter(tenantId, config);
        tenantRateLimiters.put(tenantId, rateLimiter);
        log.info("Configured rate limit for tenant {}: {} req/{}s", tenantId, limit, periodSeconds);
    }

    public int getAvailablePermits(String tenantId) {
        RateLimiter rateLimiter = tenantRateLimiters.get(tenantId);
        if (rateLimiter == null) return defaultLimit;
        return rateLimiter.getMetrics().getAvailablePermissions();
    }

    public void resetTenantLimit(String tenantId) {
        tenantRateLimiters.remove(tenantId);
        registry.remove(tenantId);
        log.debug("Rate limit reset for tenant: {}", tenantId);
    }
}
