package com.imscpaas.gateway.service;

import com.imscpaas.gateway.model.ApiKeyInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
public class ApiKeyService {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyService.class);

    private final WebClient webClient;
    private final ReactiveCircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public ApiKeyService(WebClient.Builder webClientBuilder,
                         ReactiveCircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.webClient = webClientBuilder.baseUrl("lb://ims-auth-service").build();
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public Mono<ApiKeyInfo> validateApiKey(String apiKey) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/auth/keys/validate")
                        .queryParam("apiKey", apiKey)
                        .build())
                .retrieve()
                .bodyToMono(ApiKeyInfo.class)
                .transform(it -> circuitBreakerFactory.create("apiKeyValidationCircuitBreaker")
                        .run(it, throwable -> fallbackApiKeyValidation(apiKey, throwable)))
                .timeout(Duration.ofSeconds(5))
                .onErrorResume(ex -> {
                    log.error("API key validation failed for key ending with {}: {}",
                            maskApiKey(apiKey), ex.getMessage());
                    return Mono.just(ApiKeyInfo.invalid());
                });
    }

    private Mono<ApiKeyInfo> fallbackApiKeyValidation(String apiKey, Throwable throwable) {
        log.warn("Circuit breaker fallback for API key validation (key ending with {}): {}",
                maskApiKey(apiKey), throwable.getMessage());
        if (throwable instanceof WebClientResponseException wcre) {
            if (wcre.getStatusCode().is4xxClientError()) {
                return Mono.just(ApiKeyInfo.invalid());
            }
        }
        return Mono.just(ApiKeyInfo.invalid());
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 8) return apiKey;
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }
}
