package com.tcpaas.voice.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class VoiceEventConsumer {

    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "voice.call.state", groupId = "voice-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void consumeCallStateEvent(@Payload Object message, Acknowledgment ack) {
        try {
            VoiceEvent event = objectMapper.convertValue(message, VoiceEvent.class);
            log.info("Received call state event: callId={}, from={}, to={}",
                    event.getCallId(), event.getPreviousStatus(), event.getCurrentStatus());
            Optional.ofNullable(event).ifPresent(this::processCallStateEvent);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing call state event: {}", e.getMessage(), e);
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = "voice.cdr", groupId = "voice-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void consumeCdrEvent(@Payload Object message, Acknowledgment ack) {
        try {
            VoiceEvent event = objectMapper.convertValue(message, VoiceEvent.class);
            log.info("Received CDR event for callId={}", event.getCallId());
            processCdrEvent(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing CDR event: {}", e.getMessage(), e);
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = "voice.recording.state", groupId = "voice-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void consumeRecordingEvent(@Payload Object message, Acknowledgment ack) {
        try {
            VoiceEvent event = objectMapper.convertValue(message, VoiceEvent.class);
            log.info("Received recording event: recordingId={}, status={}",
                    event.getCallId(), event.getCurrentStatus());
            processRecordingEvent(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing recording event: {}", e.getMessage(), e);
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = "voice.dtmf", groupId = "voice-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void consumeDtmfEvent(@Payload Object message, Acknowledgment ack) {
        try {
            VoiceEvent event = objectMapper.convertValue(message, VoiceEvent.class);
            log.info("Received DTMF event for callId={}: {}", event.getCallId(), event.getPayload());
            processDtmfEvent(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing DTMF event: {}", e.getMessage(), e);
            ack.acknowledge();
        }
    }

    private void processCallStateEvent(VoiceEvent event) {
        log.debug("Processing call state change: {} -> {} for call {}",
                event.getPreviousStatus(), event.getCurrentStatus(), event.getCallId());
    }

    private void processCdrEvent(VoiceEvent event) {
        log.debug("Processing CDR for call {}", event.getCallId());
    }

    private void processRecordingEvent(VoiceEvent event) {
        log.debug("Processing recording event for call {}", event.getCallId());
    }

    private void processDtmfEvent(VoiceEvent event) {
        log.debug("Processing DTMF event for call {}", event.getCallId());
    }
}
