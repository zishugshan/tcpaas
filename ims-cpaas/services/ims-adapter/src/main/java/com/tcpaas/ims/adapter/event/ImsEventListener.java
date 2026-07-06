package com.tcpaas.ims.adapter.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsEventListener {

    private final SipEventTranslator sipEventTranslator;
    private final DiameterEventTranslator diameterEventTranslator;

    @KafkaListener(topics = "#{'${kafka.topics.ims-registration:ims.registration}'}",
            groupId = "${kafka.consumer.group-id:ims-adapter-group}")
    public void onRegistrationEvent(@Payload ImsEvent event, Acknowledgment ack,
                                    @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                                    @Header(KafkaHeaders.OFFSET) long offset) {
        try {
            log.trace("Received registration event: {} on partition {} offset {}",
                    event.getEventId(), partition, offset);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing registration event {}: {}", event.getEventId(), e.getMessage());
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${kafka.topics.ims-call:ims.call}'}",
            groupId = "${kafka.consumer.group-id:ims-adapter-group}")
    public void onCallEvent(@Payload ImsEvent event, Acknowledgment ack,
                            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                            @Header(KafkaHeaders.OFFSET) long offset) {
        try {
            log.trace("Received call event: {} on partition {} offset {}",
                    event.getEventId(), partition, offset);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing call event {}: {}", event.getEventId(), e.getMessage());
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${kafka.topics.ims-media:ims.media}'}",
            groupId = "${kafka.consumer.group-id:ims-adapter-group}")
    public void onMediaEvent(@Payload ImsEvent event, Acknowledgment ack) {
        try {
            log.trace("Received media event: {}", event.getEventId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing media event: {}", e.getMessage());
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${kafka.topics.ims-charging:ims.charging}'}",
            groupId = "${kafka.consumer.group-id:ims-adapter-group}")
    public void onChargingEvent(@Payload ImsEvent event, Acknowledgment ack) {
        try {
            log.trace("Received charging event: {}", event.getEventId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing charging event: {}", e.getMessage());
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${kafka.topics.ims-diameter:ims.diameter}'}",
            groupId = "${kafka.consumer.group-id:ims-adapter-group}")
    public void onDiameterEvent(@Payload ImsEvent event, Acknowledgment ack) {
        try {
            log.trace("Received diameter event: {}", event.getEventId());
            if (event.getType() == ImsEvent.EventType.DIAMETER_ERROR) {
                log.warn("Diameter error event: {}", event.getPayload());
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing diameter event: {}", e.getMessage());
            ack.nack(Duration.ofMillis(1000));
        }
    }

    @KafkaListener(topics = "#{'${kafka.topics.ims-system:ims.system}'}",
            groupId = "${kafka.consumer.group-id:ims-adapter-group}")
    public void onSystemEvent(@Payload ImsEvent event, Acknowledgment ack) {
        try {
            log.info("System event: {} - {}", event.getType(), event.getPayload());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing system event: {}", e.getMessage());
            ack.nack(Duration.ofMillis(1000));
        }
    }
}
