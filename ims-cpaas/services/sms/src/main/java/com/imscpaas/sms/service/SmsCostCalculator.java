package com.imscpaas.sms.service;

import com.imscpaas.sms.config.SmsProviderConfig;
import com.imscpaas.sms.util.MessageSplitter;
import com.imscpaas.sms.util.PhoneNumberUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SmsCostCalculator {

    private final SmsProviderConfig providerConfig;
    private final MessageSplitter messageSplitter;
    private final PhoneNumberUtil phoneNumberUtil;

    public BigDecimal calculateCost(String message, String destination, String preferredProvider) {
        int segments = messageSplitter.calculateSegments(message);
        String countryCode = phoneNumberUtil.extractCountryCode(destination);

        if (preferredProvider != null) {
            Optional<SmsProviderConfig.ProviderConfig> provider = providerConfig.getConfigs()
                    .stream()
                    .filter(c -> c.getName().equals(preferredProvider) && c.isEnabled())
                    .findFirst();
            if (provider.isPresent()) {
                return BigDecimal.valueOf(provider.get().getCostPerSegment())
                        .multiply(BigDecimal.valueOf(segments))
                        .setScale(4, RoundingMode.HALF_UP);
            }
        }

        List<SmsProviderConfig.ProviderConfig> available = providerConfig.getConfigs()
                .stream()
                .filter(c -> c.isEnabled() &&
                        (c.getSupportedCountries().isEmpty() ||
                         c.getSupportedCountries().contains(countryCode)))
                .sorted(Comparator.comparingDouble(SmsProviderConfig.ProviderConfig::getCostPerSegment))
                .toList();

        if (available.isEmpty()) {
            return BigDecimal.valueOf(0.0050)
                    .multiply(BigDecimal.valueOf(segments))
                    .setScale(4, RoundingMode.HALF_UP);
        }

        return BigDecimal.valueOf(available.get(0).getCostPerSegment())
                .multiply(BigDecimal.valueOf(segments))
                .setScale(4, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateCostForSegments(int segments, String countryCode) {
        List<SmsProviderConfig.ProviderConfig> available = providerConfig.getConfigs()
                .stream()
                .filter(c -> c.isEnabled() &&
                        (c.getSupportedCountries().isEmpty() ||
                         c.getSupportedCountries().contains(countryCode)))
                .sorted(Comparator.comparingDouble(SmsProviderConfig.ProviderConfig::getCostPerSegment))
                .toList();

        if (available.isEmpty()) {
            return BigDecimal.valueOf(0.0050)
                    .multiply(BigDecimal.valueOf(segments))
                    .setScale(4, RoundingMode.HALF_UP);
        }

        return BigDecimal.valueOf(available.get(0).getCostPerSegment())
                .multiply(BigDecimal.valueOf(segments))
                .setScale(4, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateBulkCost(int totalSegments, String countryCode) {
        BigDecimal perSegmentCost = calculateCostForSegments(1, countryCode);
        return perSegmentCost
                .multiply(BigDecimal.valueOf(totalSegments))
                .multiply(BigDecimal.valueOf(0.95))
                .setScale(4, RoundingMode.HALF_UP);
    }
}
