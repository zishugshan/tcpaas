package com.tcpaas.voice.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class VoiceEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Async("voiceTaskExecutor")
    public CompletableFuture<SendResult<String, Object>> publishCallStateEvent(
            String callId, String tenantId, String orgId, String projectId,
            String from, String to, String previousStatus, String currentStatus,
            Map<String, Object> payload) {
        VoiceEvent event = VoiceEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("CALL_STATE_CHANGE")
                .callId(callId)
                .tenantId(tenantId)
                .orgId(orgId)
                .projectId(projectId)
                .fromNumber(from)
                .toNumber(to)
                .previousStatus(previousStatus)
                .currentStatus(currentStatus)
                .payload(payload)
                .timestamp(Instant.now())
                .source("voice-service")
                .build();
        return publishEvent("voice.call.state", callId, event);
    }

    @Async("voiceTaskExecutor")
    public CompletableFuture<SendResult<String, Object>> publishCdrEvent(
            String callId, String tenantId, Map<String, Object> cdrData) {
        VoiceEvent event = VoiceEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("CALL_CDR")
                .callId(callId)
                .tenantId(tenantId)
                .payload(cdrData)
                .timestamp(Instant.now())
                .source("voice-service")
                .build();
        return publishEvent("voice.cdr", callId, event);
    }

    @Async("voiceTaskExecutor")
    public CompletableFuture<SendResult<String, Object>> publishRecordingEvent(
            String callId, String recordingId, String status, Map<String, Object> payload) {
        VoiceEvent event = VoiceEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("RECORDING_STATE_CHANGE")
                .callId(callId)
                .currentStatus(status)
                .payload(payload)
                .timestamp(Instant.now())
                .source("voice-service")
                .build();
        return publishEvent("voice.recording.state", recordingId, event);
    }

    @Async("voiceTaskExecutor")
    public CompletableFuture<SendResult<String, Object>> publishDtmfEvent(
            String callId, String digits, Map<String, Object> payload) {
        VoiceEvent event = VoiceEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("DTMF_RECEIVED")
                .callId(callId)
                .payload(payload)
                .timestamp(Instant.now())
                .source("voice-service")
                .build();
        return publishEvent("voice.dtmf", callId, event);
    }

    private CompletableFuture<SendResult<String, Object>> publishEvent(String topic, String key, Object event) {
        try {
            log.debug("Publishing event to topic {}: {}", topic, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize event for logging", e);
        }
        return kafkaTemplate.send(topic, key, event);
    }
}
