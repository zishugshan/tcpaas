package com.tcpaas.voice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcpaas.voice.dto.CallStatusWebhook;
import com.tcpaas.voice.dto.DtmfWebhook;
import com.tcpaas.voice.dto.RecordingStatusWebhook;
import com.tcpaas.voice.model.CallRecording;
import com.tcpaas.voice.model.VoiceCall;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceWebhookService {

    @Qualifier("webhookRestTemplate")
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Async("webhookTaskExecutor")
    public CompletableFuture<Void> fireCallStatusWebhook(VoiceCall voiceCall) {
        if (voiceCall.getStatusCallbackUrl() == null && voiceCall.getCallWebhookUrl() == null) {
            return CompletableFuture.completedFuture(null);
        }

        String webhookUrl = voiceCall.getStatusCallbackUrl() != null
                ? voiceCall.getStatusCallbackUrl() : voiceCall.getCallWebhookUrl();

        CallStatusWebhook payload = CallStatusWebhook.builder()
                .callId(voiceCall.getCallId())
                .from(voiceCall.getFromNumber())
                .to(voiceCall.getToNumber())
                .direction(voiceCall.getDirection().name())
                .callStatus(voiceCall.getStatus().name())
                .sipTrunkId(voiceCall.getSipTrunkId())
                .sessionId(voiceCall.getSessionId())
                .duration(voiceCall.getDuration())
                .errorMessage(voiceCall.getErrorMessage())
                .timestamp(Instant.now())
                .accountSid(voiceCall.getTenantId())
                .apiVersion("v1")
                .build();

        return sendWebhook(webhookUrl, "call-status", payload);
    }

    @Async("webhookTaskExecutor")
    public CompletableFuture<Void> fireRecordingStatusWebhook(CallRecording recording) {
        if (recording.getRecordingWebhookUrl() == null) {
            return CompletableFuture.completedFuture(null);
        }

        RecordingStatusWebhook payload = RecordingStatusWebhook.builder()
                .recordingId(recording.getRecordingId())
                .callId(recording.getCallId())
                .recordingStatus(recording.getStatus().name())
                .fileUrl(recording.getFileUrl())
                .format(recording.getFormat())
                .duration(recording.getDuration())
                .fileSizeBytes(recording.getFileSizeBytes())
                .errorMessage(recording.getErrorMessage())
                .timestamp(Instant.now())
                .accountSid(recording.getTenantId())
                .build();

        return sendWebhook(recording.getRecordingWebhookUrl(), "recording-status", payload);
    }

    @Async("webhookTaskExecutor")
    public CompletableFuture<Void> fireDtmfWebhook(String webhookUrl, String callId, String digits) {
        if (webhookUrl == null) return CompletableFuture.completedFuture(null);

        DtmfWebhook payload = DtmfWebhook.builder()
                .callId(callId)
                .digits(digits)
                .durationMs(100)
                .timestamp(Instant.now())
                .build();

        return sendWebhook(webhookUrl, "dtmf", payload);
    }

    private CompletableFuture<Void> sendWebhook(String url, String type, Object payload) {
        return CompletableFuture.runAsync(() -> {
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("X-Webhook-Type", type);
                headers.set("X-Webhook-Id", UUID.randomUUID().toString());
                headers.set("X-Webhook-Timestamp", Instant.now().toString());

                Map<String, Object> envelope = Map.of(
                        "type", type,
                        "data", payload,
                        "timestamp", Instant.now().toString()
                );

                HttpEntity<Map<String, Object>> request = new HttpEntity<>(envelope, headers);
                String response = restTemplate.postForObject(url, request, String.class);
                log.debug("Webhook {} sent to {}, response: {}", type, url, response);
            } catch (Exception e) {
                log.error("Failed to send webhook {} to {}: {}", type, url, e.getMessage());
            }
        });
    }

    public void handleIncomingWebhook(String type, Map<String, Object> payload) {
        log.info("Received incoming webhook: type={}", type);
        switch (type) {
            case "call-status" -> handleCallStatusWebhook(payload);
            case "recording-status" -> handleRecordingStatusWebhook(payload);
            case "dtmf" -> handleDtmfWebhook(payload);
            default -> log.warn("Unknown webhook type: {}", type);
        }
    }

    private void handleCallStatusWebhook(Map<String, Object> payload) {
        log.debug("Processing call status webhook: {}", payload);
    }

    private void handleRecordingStatusWebhook(Map<String, Object> payload) {
        log.debug("Processing recording status webhook: {}", payload);
    }

    private void handleDtmfWebhook(Map<String, Object> payload) {
        log.debug("Processing DTMF webhook: {}", payload);
    }
}
