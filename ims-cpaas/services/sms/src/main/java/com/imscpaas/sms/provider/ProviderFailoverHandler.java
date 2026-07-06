package com.imscpaas.sms.provider;

import com.imscpaas.sms.config.SmsProviderConfig;
import com.imscpaas.sms.model.SmsProviderType;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ProviderFailoverHandler {

    private final Map<String, SmsProvider> smsProviders;
    private final List<SmsProviderConfig.ProviderConfig> providerConfigs;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final Map<String, CircuitBreaker> circuitBreakers;

    public ProviderFailoverHandler(List<SmsProvider> allProviders,
                                    List<SmsProviderConfig.ProviderConfig> providerConfigs) {
        this.smsProviders = new ConcurrentHashMap<>();
        for (SmsProviderConfig.ProviderConfig cfg : providerConfigs) {
            SmsProvider provider = allProviders.stream()
                    .filter(p -> matchesType(p, cfg.getType()))
                    .findFirst()
                    .orElse(null);
            if (provider != null) {
                smsProviders.put(cfg.getName(), provider);
            }
        }
        this.providerConfigs = providerConfigs;
        this.circuitBreakerRegistry = CircuitBreakerRegistry.ofDefaults();
        this.circuitBreakers = new ConcurrentHashMap<>();
    }

    private static boolean matchesType(SmsProvider provider, String type) {
        SmsProviderType providerType;
        try {
            providerType = SmsProviderType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            return false;
        }
        return switch (providerType) {
            case SMPP -> provider instanceof SmppProvider;
            case IMS -> provider instanceof ImsSmsProvider;
            case HTTP -> provider instanceof HttpProvider;
            default -> false;
        };
    }

    @PostConstruct
    public void init() {
        for (SmsProviderConfig.ProviderConfig config : providerConfigs) {
            if (smsProviders.containsKey(config.getName())) {
                CircuitBreakerConfig cbConfig = CircuitBreakerConfig.custom()
                        .failureRateThreshold(50)
                        .waitDurationInOpenState(Duration.ofSeconds(30))
                        .permittedNumberOfCallsInHalfOpenState(3)
                        .slidingWindowSize(10)
                        .minimumNumberOfCalls(5)
                        .build();

                CircuitBreaker circuitBreaker = circuitBreakerRegistry
                        .circuitBreaker(config.getName(), cbConfig);
                circuitBreakers.put(config.getName(), circuitBreaker);

                circuitBreaker.getEventPublisher()
                        .onStateTransition(event ->
                                log.info("Circuit breaker '{}' state changed: {} -> {}",
                                        config.getName(),
                                        event.getStateTransition().getFromState(),
                                        event.getStateTransition().getToState()));
            }
        }
    }

    public SmsProvider getAnyAvailable() {
        return providerConfigs.stream()
                .filter(c -> c.isEnabled() && smsProviders.containsKey(c.getName()))
                .sorted(Comparator.comparingInt(SmsProviderConfig.ProviderConfig::getPriority))
                .map(c -> smsProviders.get(c.getName()))
                .filter(p -> {
                    CircuitBreaker cb = circuitBreakers.get(p.getProviderName());
                    return p.isAvailable() && (cb == null || cb.tryAcquirePermission());
                })
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No SMS providers available"));
    }

    public SmsProvider getProviderWithFallback(String preferredProvider) {
        SmsProvider preferred = smsProviders.get(preferredProvider);
        if (preferred != null) {
            CircuitBreaker cb = circuitBreakers.get(preferredProvider);
            if (preferred.isAvailable() && (cb == null || cb.tryAcquirePermission())) {
                return preferred;
            }
        }

        log.warn("Preferred provider {} unavailable, failing over", preferredProvider);
        return getAnyAvailable();
    }

    public void reportFailure(String providerName, Throwable error) {
        CircuitBreaker cb = circuitBreakers.get(providerName);
        if (cb != null) {
            cb.onError(0L, TimeUnit.MILLISECONDS, error);
            log.debug("Reported failure to circuit breaker for provider {}", providerName);
        }
    }

    public void reportSuccess(String providerName) {
        CircuitBreaker cb = circuitBreakers.get(providerName);
        if (cb != null) {
            cb.onSuccess(0L, TimeUnit.MILLISECONDS);
            log.debug("Reported success to circuit breaker for provider {}", providerName);
        }
    }

    public CircuitBreaker.State getCircuitBreakerState(String providerName) {
        CircuitBreaker cb = circuitBreakers.get(providerName);
        return cb != null ? cb.getState() : CircuitBreaker.State.CLOSED;
    }

    public boolean isProviderAvailable(String providerName) {
        SmsProvider provider = smsProviders.get(providerName);
        if (provider == null || !provider.isAvailable()) {
            return false;
        }
        CircuitBreaker cb = circuitBreakers.get(providerName);
        return cb == null || cb.tryAcquirePermission();
    }
}
