package com.imscpaas.sms.config;

import com.imscpaas.sms.provider.ProviderFailoverHandler;
import com.imscpaas.sms.provider.SmsProvider;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "sms.providers")
@Data
public class SmsProviderConfig {

    private List<ProviderConfig> configs = new ArrayList<>();

    @Data
    public static class ProviderConfig {
        private String name;
        private String type;
        private int priority;
        private boolean enabled = true;
        private double costPerSegment;
        private List<String> supportedCountries = new ArrayList<>();
        private java.util.Map<String, String> properties = new java.util.concurrent.ConcurrentHashMap<>();
    }

    @Bean
    public ProviderFailoverHandler providerFailoverHandler(
            List<SmsProvider> allProviders) {
        return new ProviderFailoverHandler(allProviders, configs);
    }
}
