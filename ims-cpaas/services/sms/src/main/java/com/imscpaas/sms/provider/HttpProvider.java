package com.imscpaas.sms.provider;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "sms.providers.http", name = "enabled", havingValue = "true", matchIfMissing = true)
public class HttpProvider implements SmsProvider {

    private final RestTemplate restTemplate;
    private final AtomicBoolean available;

    @Value("${sms.providers.http.base-url:}")
    private String baseUrl;

    @Value("${sms.providers.http.api-key:}")
    private String apiKey;

    @Value("${sms.providers.http.api-secret:}")
    private String apiSecret;

    @Value("${sms.providers.http.send-endpoint:/send}")
    private String sendEndpoint;

    @Value("${sms.providers.http.auth-header:Authorization}")
    private String authHeader;

    @Value("${sms.providers.http.auth-scheme:Bearer}")
    private String authScheme;

    public HttpProvider() {
        this.restTemplate = new RestTemplate();
        this.available = new AtomicBoolean(true);
    }

    @Override
    public String sendMessage(String from, String to, String body, int segmentCount, String encoding) {
        if (!isAvailable()) {
            throw new RuntimeException("HTTP SMS provider is not available");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set(authHeader, authScheme + " " + apiKey);

            Map<String, Object> requestBody = new ConcurrentHashMap<>();
            requestBody.put("from", from);
            requestBody.put("to", to);
            requestBody.put("text", body);
            requestBody.put("encoding", encoding);
            requestBody.put("segments", segmentCount);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            String url = baseUrl + sendEndpoint;
            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object messageId = response.getBody().get("messageId");
                if (messageId == null) {
                    messageId = response.getBody().get("id");
                }
                String msgId = messageId != null ? messageId.toString() : java.util.UUID.randomUUID().toString();
                log.info("HTTP SMS sent: from={}, to={}, msgId={}", from, to, msgId);
                return msgId;
            } else {
                throw new RuntimeException("HTTP provider returned: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("HTTP SMS send failed: {}", e.getMessage());
            available.set(false);
            throw new RuntimeException("HTTP SMS send failed: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isAvailable() {
        return available.get();
    }

    @Override
    public String getProviderName() {
        return "http-provider";
    }

    @Override
    public void healthCheck() {
        try {
            String url = baseUrl + "/health";
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            available.set(response.getStatusCode().is2xxSuccessful());
        } catch (Exception e) {
            log.warn("HTTP provider health check failed: {}", e.getMessage());
            available.set(false);
        }
    }
}
