package com.imscpaas.sms.service;

import com.imscpaas.sms.dto.IncomingMessageResponse;
import com.imscpaas.sms.event.SmsEventPublisher;
import com.imscpaas.sms.model.MessageDirection;
import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.model.SmsMessage;
import com.imscpaas.sms.repository.SmsMessageRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SmsInboundService {

    private static final Logger log = LoggerFactory.getLogger(SmsInboundService.class);

    private final SmsMessageRepository messageRepository;
    private final SmsEventPublisher eventPublisher;

    @Transactional
    public IncomingMessageResponse processInboundMessage(
            String from, String to, String body, String tenantId,
            String providerName, String mccMnc, Map<String, Object> metadata) {

        SmsMessage message = SmsMessage.builder()
                .tenantId(tenantId != null ? tenantId : "system")
                .organizationId("inbound")
                .fromNumber(from)
                .toNumber(to)
                .body(body)
                .status(MessageStatus.DELIVERED)
                .direction(MessageDirection.INBOUND)
                .segmentCount(1)
                .cost(java.math.BigDecimal.ZERO)
                .currency("USD")
                .providerName(providerName)
                .mccMnc(mccMnc)
                .deliveredAt(Instant.now())
                .metadata(metadata)
                .build();

        message = messageRepository.save(message);

        log.info("Processed inbound message from {} to {}: {} chars", from, to, body.length());

        eventPublisher.publishMessageDelivered(message);

        fireWebhook(message);

        return IncomingMessageResponse.builder()
                .messageId(message.getId())
                .from(from)
                .to(to)
                .body(body)
                .receivedAt(message.getCreatedAt())
                .build();
    }

    @Transactional
    public IncomingMessageResponse processInboundWebhook(
            String from, String to, String body,
            String providerMessageId, String providerName) {

        return processInboundMessage(from, to, body, null, providerName, null, Map.of(
                "providerMessageId", providerMessageId != null ? providerMessageId : "",
                "source", "webhook"
        ));
    }

    @Async("webhookExecutor")
    protected void fireWebhook(SmsMessage message) {
        try {
            if (message.getMetadata() != null && message.getMetadata().containsKey("webhookUrl")) {
                String webhookUrl = (String) message.getMetadata().get("webhookUrl");
                org.springframework.web.client.RestTemplate restTemplate =
                        new org.springframework.web.client.RestTemplate();
                org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
                headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

                Map<String, Object> payload = new java.util.HashMap<>();
                payload.put("messageId", message.getId().toString());
                payload.put("from", message.getFromNumber());
                payload.put("to", message.getToNumber());
                payload.put("body", message.getBody());
                payload.put("receivedAt", message.getCreatedAt());

                org.springframework.http.HttpEntity<Map<String, Object>> entity =
                        new org.springframework.http.HttpEntity<>(payload, headers);

                restTemplate.postForEntity(webhookUrl, entity, String.class);
                log.debug("Inbound webhook fired for message {} to {}", message.getId(), webhookUrl);
            }
        } catch (Exception e) {
            log.debug("No webhook configured for inbound message or webhook failed: {}", e.getMessage());
        }
    }
}
