package com.imscpaas.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

@Configuration
public class RouteConfig {

    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if (userId == null) {
                userId = exchange.getRequest().getHeaders().getFirst("X-API-Key");
            }
            if (userId == null) {
                userId = "anonymous";
            }
            return Mono.just("user:" + userId);
        };
    }

    @Bean
    public KeyResolver hostKeyResolver() {
        return exchange -> {
            String host = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getHostString()
                    : "unknown";
            return Mono.just("host:" + host);
        };
    }

    @Bean
    public KeyResolver compositeKeyResolver(KeyResolver tenantKeyResolver,
                                            KeyResolver apiKeyResolver,
                                            KeyResolver pathKeyResolver) {
        return exchange -> tenantKeyResolver.resolve(exchange)
                .flatMap(tenant -> apiKeyResolver.resolve(exchange)
                        .flatMap(apiKey -> pathKeyResolver.resolve(exchange)
                                .map(path -> tenant + ":" + apiKey + ":" + path)));
    }
}
