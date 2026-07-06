package com.imscpaas.sms.provider;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "sms.providers.smpp", name = "enabled", havingValue = "true", matchIfMissing = false)
public class SmppProvider implements SmsProvider {

    private final AtomicBoolean available;

    @Value("${sms.providers.smpp.host:localhost}")
    private String host;

    @Value("${sms.providers.smpp.port:2775}")
    private int port;

    @Value("${sms.providers.smpp.system-id:}")
    private String systemId;

    public SmppProvider() {
        this.available = new AtomicBoolean(false);
    }

    @PostConstruct
    public void connect() {
        log.info("SMPP provider stub initialized (would connect to {}:{} as {})", host, port, systemId);
        available.set(true);
    }

    @Override
    public String sendMessage(String from, String to, String body, int segmentCount, String encoding) {
        if (!isAvailable()) {
            throw new RuntimeException("SMPP session not available");
        }
        String messageId = java.util.UUID.randomUUID().toString();
        log.info("SMPP stub: sent from={}, to={}, msgId={}, encoding={}",
                from, to, messageId, encoding);
        return messageId;
    }

    @Override
    public boolean isAvailable() {
        return available.get();
    }

    @Override
    public String getProviderName() {
        return "smpp-" + systemId;
    }

    @Override
    public void healthCheck() {
        log.debug("SMPP stub health check: available={}", available.get());
    }

    @PreDestroy
    public void unbind() {
        log.info("SMPP provider stub shut down");
        available.set(false);
    }
}
