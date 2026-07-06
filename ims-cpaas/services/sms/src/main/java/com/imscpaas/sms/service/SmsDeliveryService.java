package com.imscpaas.sms.service;

import com.imscpaas.sms.event.SmsEventPublisher;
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
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SmsDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(SmsDeliveryService.class);

    private final SmsMessageRepository messageRepository;
    private final SmsEventPublisher eventPublisher;

    @Transactional
    public void processDeliveryReceipt(String providerMessageId, MessageStatus status, String statusReason) {
        Optional<SmsMessage> messageOpt = messageRepository.findByProviderMessageId(providerMessageId);
        if (messageOpt.isEmpty()) {
            log.warn("Delivery receipt for unknown provider message ID: {}", providerMessageId);
            return;
        }

        SmsMessage message = messageOpt.get();
        MessageStatus currentStatus = message.getStatus();

        if (currentStatus == MessageStatus.DELIVERED || currentStatus == MessageStatus.FAILED) {
            log.debug("Message {} already in final state {}, ignoring delivery receipt",
                    message.getId(), currentStatus);
            return;
        }

        message.setStatus(status);
        message.setStatusReason(statusReason);

        if (status == MessageStatus.DELIVERED) {
            message.setDeliveredAt(Instant.now());
            log.info("Message {} delivered successfully", message.getId());
        } else if (status == MessageStatus.FAILED) {
            log.warn("Message {} failed delivery: {}", message.getId(), statusReason);
        }

        messageRepository.save(message);

        fireWebhook(message);

        if (status == MessageStatus.DELIVERED) {
            eventPublisher.publishMessageDelivered(message);
        } else if (status == MessageStatus.FAILED) {
            eventPublisher.publishMessageFailed(message);
        }
    }

    @Transactional
    public void processDeliveryReceiptByMessageId(String messageId, String status, String statusReason) {
        try {
            Optional<SmsMessage> messageOpt = messageRepository.findById(
                    java.util.UUID.fromString(messageId));
            if (messageOpt.isEmpty()) {
                log.warn("Delivery receipt for unknown message ID: {}", messageId);
                return;
            }
            SmsMessage message = messageOpt.get();
            MessageStatus newStatus;
            try {
                newStatus = MessageStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("Unknown delivery status: {} for message {}", status, messageId);
                return;
            }
            message.setStatus(newStatus);
            message.setStatusReason(statusReason);
            if (newStatus == MessageStatus.DELIVERED) {
                message.setDeliveredAt(Instant.now());
            }
            messageRepository.save(message);
            fireWebhook(message);
            eventPublisher.publishDeliveryReceipt(message);
        } catch (Exception e) {
            log.error("Error processing delivery receipt for message {}: {}", messageId, e.getMessage(), e);
        }
    }

    @Async("webhookExecutor")
    protected void fireWebhook(SmsMessage message) {
        String webhookUrl = message.getWebhookUrl();
        if (webhookUrl == null || webhookUrl.isBlank()) {
            return;
        }

        try {
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

            java.util.Map<String, Object> payload = new java.util.HashMap<>();
            payload.put("messageId", message.getId().toString());
            payload.put("to", message.getToNumber());
            payload.put("status", message.getStatus().name());
            payload.put("statusReason", message.getStatusReason());
            payload.put("deliveredAt", message.getDeliveredAt());
            payload.put("sentAt", message.getSentAt());

            org.springframework.http.HttpEntity<java.util.Map<String, Object>> entity =
                    new org.springframework.http.HttpEntity<>(payload, headers);

            restTemplate.postForEntity(webhookUrl, entity, String.class);
            log.debug("Webhook fired for message {} to {}", message.getId(), webhookUrl);
        } catch (Exception e) {
            log.error("Failed to fire webhook for message {} to {}: {}",
                    message.getId(), webhookUrl, e.getMessage());
        }
    }
}
