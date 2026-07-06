package com.imscpaas.sms.service;

import com.imscpaas.sms.exception.RateLimitExceededException;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(SmsRateLimiter.class);

    private final RedissonClient redissonClient;
    private final long defaultMaxBurst;
    private final long defaultRefillRate;

    public SmsRateLimiter(RedissonClient redissonClient,
                          @Value("${sms.rate-limiter.max-burst:100}") long defaultMaxBurst,
                          @Value("${sms.rate-limiter.refill-rate:10}") long defaultRefillRate) {
        this.redissonClient = redissonClient;
        this.defaultMaxBurst = defaultMaxBurst;
        this.defaultRefillRate = defaultRefillRate;
    }

    @RateLimiter(name = "smsRateLimiter")
    public void checkRateLimit(String tenantId, String projectId) {
        String key = "ratelimit:sms:" + tenantId + ":" + (projectId != null ? projectId : "default");
        RRateLimiter rateLimiter = redissonClient.getRateLimiter(key);
        rateLimiter.trySetRate(RateType.OVERALL, defaultMaxBurst, defaultRefillRate, RateIntervalUnit.SECONDS);
        if (!rateLimiter.tryAcquire(1)) {
            log.warn("Rate limit exceeded for tenant {}", tenantId);
            throw new RateLimitExceededException(tenantId, rateLimiter.availablePermits());
        }
    }

    public long getAvailableTokens(String tenantId) {
        String key = "ratelimit:sms:" + tenantId + ":default";
        RRateLimiter rateLimiter = redissonClient.getRateLimiter(key);
        return rateLimiter.availablePermits();
    }

    public void resetRateLimit(String tenantId) {
        String key = "ratelimit:sms:" + tenantId + ":default";
        redissonClient.getKeys().delete(key);
    }
}
