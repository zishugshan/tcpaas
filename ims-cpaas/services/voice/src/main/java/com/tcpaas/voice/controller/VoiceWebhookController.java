package com.tcpaas.voice.controller;

import com.tcpaas.voice.service.VoiceWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/voice/webhooks")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Webhooks", description = "Webhook endpoints for receiving call events from IMS network")
public class VoiceWebhookController {

    private final VoiceWebhookService webhookService;

    @PostMapping("/call-status")
    @Operation(summary = "Receive call status webhooks from IMS/telecom network")
    public ResponseEntity<Map<String, String>> receiveCallStatus(
            @RequestBody Map<String, Object> payload) {
        log.info("Received call status webhook: {}", payload);
        webhookService.handleIncomingWebhook("call-status", payload);
        return ResponseEntity.ok(Map.of("status", "received"));
    }

    @PostMapping("/recording-status")
    @Operation(summary = "Receive recording status webhooks from media server")
    public ResponseEntity<Map<String, String>> receiveRecordingStatus(
            @RequestBody Map<String, Object> payload) {
        log.info("Received recording status webhook: {}", payload);
        webhookService.handleIncomingWebhook("recording-status", payload);
        return ResponseEntity.ok(Map.of("status", "received"));
    }

    @PostMapping("/dtmf")
    @Operation(summary = "Receive DTMF digit webhooks from IMS network")
    public ResponseEntity<Map<String, String>> receiveDtmf(
            @RequestBody Map<String, Object> payload) {
        log.info("Received DTMF webhook: {}", payload);
        webhookService.handleIncomingWebhook("dtmf", payload);
        return ResponseEntity.ok(Map.of("status", "received"));
    }

    @PostMapping("/sip")
    @Operation(summary = "Receive SIP signaling webhooks")
    public ResponseEntity<Map<String, String>> receiveSipEvent(
            @RequestBody Map<String, Object> payload) {
        log.info("Received SIP webhook: {}", payload);
        webhookService.handleIncomingWebhook("sip", payload);
        return ResponseEntity.ok(Map.of("status", "received"));
    }
}
