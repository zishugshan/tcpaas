package com.tcpaas.voice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class VoiceCostCalculator {

    private static final BigDecimal DEFAULT_RATE_PER_MINUTE = new BigDecimal("0.0085");
    private static final int BILLING_INCREMENT_SECONDS = 60;
    private static final int MINIMUM_BILLING_SECONDS = 60;

    private final Map<String, BigDecimal> tenantRates = new ConcurrentHashMap<>();

    public BigDecimal calculateCost(Duration duration, BigDecimal ratePerMinute) {
        if (duration == null || duration.isNegative() || duration.isZero()) {
            return BigDecimal.ZERO;
        }

        BigDecimal rate = ratePerMinute != null ? ratePerMinute : DEFAULT_RATE_PER_MINUTE;
        long totalSeconds = duration.getSeconds();
        int billableSeconds = calculateBillableSeconds(totalSeconds);
        BigDecimal minutes = BigDecimal.valueOf(billableSeconds).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal cost = minutes.multiply(rate).setScale(4, RoundingMode.HALF_UP);

        log.debug("Cost calculated: duration={}s, billable={}s, rate={}/min, cost={}",
                totalSeconds, billableSeconds, rate, cost);

        return cost;
    }

    public BigDecimal calculateCost(Duration duration) {
        return calculateCost(duration, null);
    }

    public void setTenantRate(String tenantId, BigDecimal ratePerMinute) {
        tenantRates.put(tenantId, ratePerMinute);
        log.info("Rate set for tenant {}: {}/min", tenantId, ratePerMinute);
    }

    private int calculateBillableSeconds(long totalSeconds) {
        if (totalSeconds <= 0) return 0;
        if (totalSeconds <= MINIMUM_BILLING_SECONDS) {
            return MINIMUM_BILLING_SECONDS;
        }
        long remainder = totalSeconds % BILLING_INCREMENT_SECONDS;
        long billable = totalSeconds;
        if (remainder > 0) {
            billable = totalSeconds + (BILLING_INCREMENT_SECONDS - remainder);
        }
        return (int) billable;
    }

    public BigDecimal estimateCost(int estimatedDurationSeconds, String tenantId) {
        BigDecimal rate = tenantRates.getOrDefault(tenantId, DEFAULT_RATE_PER_MINUTE);
        int billableSeconds = calculateBillableSeconds(estimatedDurationSeconds);
        BigDecimal minutes = BigDecimal.valueOf(billableSeconds)
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        return minutes.multiply(rate).setScale(4, RoundingMode.HALF_UP);
    }
}
