package com.tcpaas.ims.adapter.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsEventPublisher {

    private final KafkaTemplate<String, ImsEvent> kafkaTemplate;

    @Value("${kafka.topics.ims-registration:ims.registration}")
    private String registrationTopic;

    @Value("${kafka.topics.ims-call:ims.call}")
    private String callTopic;

    @Value("${kafka.topics.ims-media:ims.media}")
    private String mediaTopic;

    @Value("${kafka.topics.ims-charging:ims.charging}")
    private String chargingTopic;

    @Value("${kafka.topics.ims-diameter:ims.diameter}")
    private String diameterTopic;

    @Value("${kafka.topics.ims-system:ims.system}")
    private String systemTopic;

    public CompletableFuture<SendResult<String, ImsEvent>> publishRegistrationEvent(ImsEvent event) {
        return publish(registrationTopic, event);
    }

    public CompletableFuture<SendResult<String, ImsEvent>> publishCallEvent(ImsEvent event) {
        return publish(callTopic, event);
    }

    public CompletableFuture<SendResult<String, ImsEvent>> publishMediaEvent(ImsEvent event) {
        return publish(mediaTopic, event);
    }

    public CompletableFuture<SendResult<String, ImsEvent>> publishChargingEvent(ImsEvent event) {
        return publish(chargingTopic, event);
    }

    public CompletableFuture<SendResult<String, ImsEvent>> publishDiameterEvent(ImsEvent event) {
        return publish(diameterTopic, event);
    }

    public CompletableFuture<SendResult<String, ImsEvent>> publishSystemEvent(ImsEvent event) {
        return publish(systemTopic, event);
    }

    private CompletableFuture<SendResult<String, ImsEvent>> publish(String topic, ImsEvent event) {
        String key = event.getCorrelationId() != null ? event.getCorrelationId() : event.getEventId();
        CompletableFuture<SendResult<String, ImsEvent>> future = kafkaTemplate.send(topic, key, event);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event {} to topic {}: {}",
                        event.getEventId(), topic, ex.getMessage());
            } else {
                log.trace("Published event {} to topic {} at offset {}",
                        event.getEventId(), topic, result.getRecordMetadata().offset());
            }
        });
        return future;
    }
}
