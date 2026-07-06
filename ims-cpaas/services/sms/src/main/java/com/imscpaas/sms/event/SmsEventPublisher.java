package com.imscpaas.sms.event;

import com.imscpaas.sms.model.SmsMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class SmsEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(SmsEventPublisher.class);

    private final KafkaTemplate<String, SmsEvent> kafkaTemplate;

    @Value("${sms.kafka.topic.sms-outbound}")
    private String smsOutboundTopic;

    @Value("${sms.kafka.topic.sms-delivery}")
    private String smsDeliveryTopic;

    @Value("${sms.kafka.topic.sms-scheduled}")
    private String smsScheduledTopic;

    public void publishMessageSent(SmsMessage message) {
        SmsEvent event = buildEvent("MESSAGE_SENT", message);
        send(smsOutboundTopic, message.getId().toString(), event);
    }

    public void publishMessageDelivered(SmsMessage message) {
        SmsEvent event = buildEvent("MESSAGE_DELIVERED", message);
        send(smsDeliveryTopic, message.getId().toString(), event);
    }

    public void publishMessageFailed(SmsMessage message) {
        SmsEvent event = buildEvent("MESSAGE_FAILED", message);
        send(smsDeliveryTopic, message.getId().toString(), event);
    }

    public void publishScheduledMessage(SmsMessage message) {
        SmsEvent event = buildEvent("MESSAGE_SCHEDULED", message);
        send(smsScheduledTopic, message.getId().toString(), event);
    }

    public void publishDeliveryReceipt(SmsMessage message) {
        SmsEvent event = buildEvent("DELIVERY_RECEIPT", message);
        send(smsDeliveryTopic, message.getId().toString(), event);
    }

    public void publishRetryMessage(SmsMessage message) {
        SmsEvent event = buildEvent("MESSAGE_RETRY", message);
        send(smsOutboundTopic, message.getId().toString(), event);
    }

    private SmsEvent buildEvent(String eventType, SmsMessage message) {
        return SmsEvent.builder()
                .eventType(eventType)
                .messageId(message.getId())
                .tenantId(message.getTenantId())
                .organizationId(message.getOrganizationId())
                .correlationId(message.getCorrelationId())
                .toNumber(message.getToNumber())
                .fromNumber(message.getFromNumber())
                .body(message.getBody())
                .status(message.getStatus().name())
                .providerName(message.getProviderName())
                .providerMessageId(message.getProviderMessageId())
                .statusReason(message.getStatusReason())
                .errorCode(message.getErrorCode())
                .timestamp(Instant.now())
                .metadata(message.getMetadata())
                .build();
    }

    private void send(String topic, String key, SmsEvent event) {
        CompletableFuture<SendResult<String, SmsEvent>> future = kafkaTemplate.send(topic, key, event);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event {} to topic {}: {}",
                        event.getEventType(), topic, ex.getMessage(), ex);
            } else {
                log.debug("Published event {} to topic {} at offset {}",
                        event.getEventType(), topic, result.getRecordMetadata().offset());
            }
        });
    }
}
