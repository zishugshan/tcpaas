package com.imscpaas.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimiterConfig {

    @Bean
    @Primary
    public RedisRateLimiter tenantRateLimiter() {
        return new RedisRateLimiter(100, 200, 1);
    }

    @Bean
    public RedisRateLimiter adminRateLimiter() {
        return new RedisRateLimiter(200, 400, 1);
    }

    @Bean
    public RedisRateLimiter publicRateLimiter() {
        return new RedisRateLimiter(50, 100, 1);
    }

    @Bean
    @Primary
    public KeyResolver tenantKeyResolver() {
        return exchange -> {
            String tenantId = exchange.getRequest().getHeaders().getFirst("X-Tenant-Id");
            if (tenantId == null) {
                tenantId = exchange.getRequest().getHeaders().getFirst("X-API-Key");
            }
            if (tenantId == null) {
                tenantId = "anonymous";
            }
            return Mono.just("tenant:" + tenantId);
        };
    }

    @Bean
    public KeyResolver apiKeyResolver() {
        return exchange -> {
            String apiKey = exchange.getRequest().getHeaders().getFirst("X-API-Key");
            if (apiKey == null) {
                apiKey = exchange.getRequest().getRemoteAddress() != null
                        ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                        : "unknown";
            }
            return Mono.just("apikey:" + apiKey);
        };
    }

    @Bean
    public KeyResolver pathKeyResolver() {
        return exchange -> {
            String path = exchange.getRequest().getURI().getPath();
            String method = exchange.getRequest().getMethod().name();
            return Mono.just("path:" + method + ":" + path);
        };
    }
}
