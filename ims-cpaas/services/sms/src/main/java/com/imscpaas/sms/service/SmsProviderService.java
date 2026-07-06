package com.imscpaas.sms.service;

import com.imscpaas.sms.config.SmsProviderConfig;
import com.imscpaas.sms.model.SmsProviderType;
import com.imscpaas.sms.provider.HttpProvider;
import com.imscpaas.sms.provider.ImsSmsProvider;
import com.imscpaas.sms.provider.ProviderFailoverHandler;
import com.imscpaas.sms.provider.SmppProvider;
import com.imscpaas.sms.provider.SmsProvider;
import com.imscpaas.sms.util.PhoneNumberUtil;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SmsProviderService {

    private static final Logger log = LoggerFactory.getLogger(SmsProviderService.class);

    private final List<SmsProvider> allProviders;
    private final ProviderFailoverHandler failoverHandler;
    private final SmsProviderConfig providerConfig;
    private final PhoneNumberUtil phoneNumberUtil;

    private final Map<String, SmsProvider> smsProviders = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        for (SmsProviderConfig.ProviderConfig cfg : providerConfig.getConfigs()) {
            SmsProvider provider = allProviders.stream()
                    .filter(p -> matchesType(p, cfg.getType()))
                    .findFirst()
                    .orElse(null);
            if (provider != null) {
                smsProviders.put(cfg.getName(), provider);
            }
        }
        log.info("Initialized provider map: {}", smsProviders.keySet());
    }

    public SmsProvider selectProvider(String destination, String preferredProvider) {
        String countryCode = phoneNumberUtil.extractCountryCode(destination);

        if (preferredProvider != null && smsProviders.containsKey(preferredProvider)) {
            Optional<SmsProviderConfig.ProviderConfig> config = providerConfig.getConfigs()
                    .stream()
                    .filter(c -> c.getName().equals(preferredProvider) && c.isEnabled())
                    .findFirst();
            if (config.isPresent() && isProviderSuitable(config.get(), countryCode)) {
                log.info("Selected preferred provider: {} for destination {}", preferredProvider, destination);
                return smsProviders.get(preferredProvider);
            }
        }

        List<SmsProviderConfig.ProviderConfig> sorted = providerConfig.getConfigs()
                .stream()
                .filter(c -> c.isEnabled() && isProviderSuitable(c, countryCode))
                .sorted(Comparator.comparingInt(SmsProviderConfig.ProviderConfig::getPriority)
                        .thenComparingDouble(SmsProviderConfig.ProviderConfig::getCostPerSegment))
                .toList();

        for (SmsProviderConfig.ProviderConfig config : sorted) {
            SmsProvider provider = smsProviders.get(config.getName());
            if (provider != null && provider.isAvailable()) {
                log.info("Selected provider: {} for destination {} (country: {}, priority: {})",
                        config.getName(), destination, countryCode, config.getPriority());
                return provider;
            }
        }

        return failoverHandler.getAnyAvailable();
    }

    public List<String> getAvailableProviders(String countryCode) {
        return providerConfig.getConfigs()
                .stream()
                .filter(c -> c.isEnabled() &&
                        (c.getSupportedCountries().isEmpty() ||
                         c.getSupportedCountries().contains(countryCode)))
                .sorted(Comparator.comparingInt(SmsProviderConfig.ProviderConfig::getPriority))
                .map(SmsProviderConfig.ProviderConfig::getName)
                .toList();
    }

    public boolean isProviderAvailable(String providerName) {
        SmsProvider provider = smsProviders.get(providerName);
        return provider != null && provider.isAvailable();
    }

    public void reportProviderFailure(String providerName, Throwable error) {
        failoverHandler.reportFailure(providerName, error);
    }

    public void reportProviderSuccess(String providerName) {
        failoverHandler.reportSuccess(providerName);
    }

    private boolean isProviderSuitable(SmsProviderConfig.ProviderConfig config, String countryCode) {
        if (countryCode == null) {
            return config.getSupportedCountries().isEmpty();
        }
        return config.getSupportedCountries().isEmpty() ||
               config.getSupportedCountries().contains(countryCode);
    }

    private boolean matchesType(SmsProvider provider, String type) {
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
}
