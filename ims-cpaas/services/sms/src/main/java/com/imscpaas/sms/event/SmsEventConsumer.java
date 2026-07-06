package com.imscpaas.sms.event;

import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.model.SmsMessage;
import com.imscpaas.sms.repository.SmsMessageRepository;
import com.imscpaas.sms.service.SmsDeliveryService;
import com.imscpaas.sms.service.SmsSendService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SmsEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SmsEventConsumer.class);

    private final SmsMessageRepository messageRepository;
    private final SmsSendService smsSendService;
    private final SmsDeliveryService smsDeliveryService;

    @Value("${sms.kafka.topic.sms-scheduled}")
    private String smsScheduledTopic;

    @KafkaListener(topics = "#{'${sms.kafka.topic.sms-outbound}'}",
                   groupId = "#{'${sms.kafka.consumer.group-id}'}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void consumeOutboundMessages(SmsEvent event, Acknowledgment ack) {
        try {
            log.info("Received outbound event: {} for message {}", event.getEventType(), event.getMessageId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing outbound event: {}", e.getMessage(), e);
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${sms.kafka.topic.sms-delivery}'}",
                   groupId = "#{'${sms.kafka.consumer.group-id}'}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void consumeDeliveryEvents(SmsEvent event, Acknowledgment ack) {
        try {
            log.info("Received delivery event: {} for message {}", event.getEventType(), event.getMessageId());

            switch (event.getEventType()) {
                case "DELIVERY_RECEIPT" -> {
                    if (event.getProviderMessageId() != null) {
                        smsDeliveryService.processDeliveryReceipt(
                                event.getProviderMessageId(),
                                MessageStatus.valueOf(event.getStatus()),
                                event.getStatusReason());
                    }
                }
                case "MESSAGE_FAILED" -> {
                    Optional<SmsMessage> msgOpt = messageRepository.findById(event.getMessageId());
                    msgOpt.ifPresent(msg -> {
                        if (msg.getRetryCount() < msg.getMaxRetries()) {
                            smsSendService.retryMessage(msg);
                        }
                    });
                }
                default -> log.debug("Ignoring delivery event type: {}", event.getEventType());
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing delivery event: {}", e.getMessage(), e);
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${sms.kafka.topic.sms-scheduled}'}",
                   groupId = "#{'${sms.kafka.consumer.group-id}'}",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void consumeScheduledMessages(SmsEvent event, Acknowledgment ack) {
        try {
            log.info("Processing scheduled message: {}", event.getMessageId());
            Optional<SmsMessage> msgOpt = messageRepository.findById(event.getMessageId());
            if (msgOpt.isPresent()) {
                SmsMessage msg = msgOpt.get();
                if (msg.getStatus() == MessageStatus.SCHEDULED) {
                    smsSendService.sendScheduledMessage(msg);
                }
            } else {
                log.warn("Scheduled message not found: {}", event.getMessageId());
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing scheduled message: {}", e.getMessage(), e);
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${sms.kafka.topic.sms-delivery}'}",
                   groupId = "#{'${sms.kafka.consumer.group-id}'}-retry",
                   containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void consumeRetryEvents(SmsEvent event, Acknowledgment ack) {
        try {
            if ("MESSAGE_RETRY".equals(event.getEventType())) {
                log.info("Processing retry for message: {}", event.getMessageId());
                Optional<SmsMessage> msgOpt = messageRepository.findById(event.getMessageId());
                msgOpt.ifPresent(msg -> {
                    if (msg.getRetryCount() < msg.getMaxRetries()) {
                        smsSendService.retryMessage(msg);
                    }
                });
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing retry event: {}", e.getMessage(), e);
            ack.nack(Duration.ofMillis(1000));
        }
    }
}
