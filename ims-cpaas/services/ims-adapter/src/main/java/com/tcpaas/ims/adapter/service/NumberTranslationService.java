package com.tcpaas.ims.adapter.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class NumberTranslationService {

    @Value("${ims.enum.default-domain:e164.tcpaas.ims.com}")
    private String defaultEnumDomain;

    @Value("${ims.enum.cache-ttl:3600}")
    private long cacheTtl;

    private final ConcurrentHashMap<String, CachedEnumResult> enumCache = new ConcurrentHashMap<>();

    private static final Pattern E164_PATTERN = Pattern.compile("^\\+?([1-9]\\d{6,14})$");
    private static final Pattern SIP_URI_PATTERN = Pattern.compile("^sip:(.+)@(.+)$");
    private static final Pattern NATIONAL_PATTERN = Pattern.compile("^(\\d{3})(\\d{3,4})(\\d{4})$");

    @PostConstruct
    public void init() {
        log.info("Number Translation Service initialized with ENUM domain: {}", defaultEnumDomain);
    }

    public Optional<String> enumLookup(String phoneNumber) {
        String normalized = normalizeNumber(phoneNumber);
        if (normalized == null) {
            return Optional.empty();
        }

        CachedEnumResult cached = enumCache.get(normalized);
        if (cached != null && !cached.isExpired()) {
            log.trace("ENUM cache hit for {}", normalized);
            return Optional.of(cached.sipUri);
        }

        String sipUri = performDnsEnumLookup(normalized);
        if (sipUri != null) {
            enumCache.put(normalized, new CachedEnumResult(sipUri, System.currentTimeMillis() + cacheTtl * 1000));
            log.debug("ENUM resolved {} -> {}", normalized, sipUri);
            return Optional.of(sipUri);
        }

        String defaultUri = "sip:" + normalized + "@" + defaultEnumDomain;
        enumCache.put(normalized, new CachedEnumResult(defaultUri, System.currentTimeMillis() + 300000));
        log.debug("ENUM fallback {} -> {}", normalized, defaultUri);
        return Optional.of(defaultUri);
    }

    public String normalizeNumber(String phoneNumber) {
        if (phoneNumber == null) return null;
        String cleaned = phoneNumber.replaceAll("[\\s\\-()\\.]", "");
        Matcher m = E164_PATTERN.matcher(cleaned);
        if (m.matches()) {
            return "+" + m.group(1);
        }
        if (cleaned.matches("\\d{10,11}")) {
            return "+" + cleaned;
        }
        return null;
    }

    public String analyzeNumber(String phoneNumber, String countryCode) {
        String normalized = normalizeNumber(phoneNumber);
        if (normalized == null) {
            return "INVALID";
        }
        String national = normalized.replaceAll("^\\+\\d{1,3}", "");
        if (national.length() <= 7) return "SHORT_CODE";
        if (national.length() == 10) return "GEOGRAPHIC";
        if (national.length() == 11 && national.startsWith("1")) return "MOBILE";
        if (national.startsWith("800") || national.startsWith("900")) return "TOLL_FREE";
        if (national.startsWith("8") && national.length() <= 7) return "SPECIAL_SERVICE";
        return "UNKNOWN_TYPE";
    }

    public String formatE164(String phoneNumber) {
        String normalized = normalizeNumber(phoneNumber);
        return normalized != null ? normalized : phoneNumber;
    }

    public void clearCache() {
        enumCache.clear();
        log.info("ENUM cache cleared");
    }

    private String performDnsEnumLookup(String e164Number) {
        String enumDomain = buildEnumDomain(e164Number);
        log.trace("Performing ENUM lookup for: {}", enumDomain);
        return null;
    }

    private String buildEnumDomain(String e164Number) {
        String digits = e164Number.replaceAll("^\\+", "");
        StringBuilder sb = new StringBuilder();
        for (int i = digits.length() - 1; i >= 0; i--) {
            sb.append(digits.charAt(i)).append('.');
        }
        sb.append(defaultEnumDomain);
        return sb.toString();
    }

    private static class CachedEnumResult {
        final String sipUri;
        final long expiryTimestamp;

        CachedEnumResult(String sipUri, long expiryTimestamp) {
            this.sipUri = sipUri;
            this.expiryTimestamp = expiryTimestamp;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTimestamp;
        }
    }
}
