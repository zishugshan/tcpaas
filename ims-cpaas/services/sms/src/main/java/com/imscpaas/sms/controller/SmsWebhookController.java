package com.imscpaas.sms.controller;

import com.imscpaas.sms.dto.SmsWebhookPayload;
import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.service.SmsDeliveryService;
import com.imscpaas.sms.service.SmsInboundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/sms/webhooks")
@RequiredArgsConstructor
@Tag(name = "SMS Webhooks", description = "Endpoints for carrier callbacks and webhook integrations")
public class SmsWebhookController {

    private static final Logger log = LoggerFactory.getLogger(SmsWebhookController.class);

    private final SmsInboundService smsInboundService;
    private final SmsDeliveryService smsDeliveryService;

    @Operation(summary = "Receive inbound SMS from carrier")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Inbound message processed"),
            @ApiResponse(responseCode = "400", description = "Invalid payload", content = @Content)
    })
    @PostMapping(value = "/inbound", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> handleInboundMessage(
            @RequestBody SmsWebhookPayload payload) {
        log.info("Received inbound webhook: from={}, to={}", payload.getFrom(), payload.getTo());

        if (payload.getFrom() == null || payload.getTo() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "from and to are required"));
        }

        smsInboundService.processInboundWebhook(
                payload.getFrom(),
                payload.getTo(),
                payload.getBody() != null ? payload.getBody() : "",
                payload.getProviderMessageId(),
                "webhook");

        return ResponseEntity.ok(Map.of("status", "accepted"));
    }

    @Operation(summary = "Receive delivery receipt from carrier")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Delivery receipt processed"),
            @ApiResponse(responseCode = "400", description = "Invalid payload", content = @Content)
    })
    @PostMapping(value = "/delivery", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> handleDeliveryReceipt(
            @RequestBody SmsWebhookPayload payload) {
        log.info("Received delivery webhook: messageId={}, status={}",
                payload.getMessageId(), payload.getStatus());

        if (payload.getMessageId() == null && payload.getProviderMessageId() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "messageId or providerMessageId is required"));
        }

        String status = payload.getStatus() != null ? payload.getStatus() : "DELIVERED";

        if (payload.getProviderMessageId() != null) {
            smsDeliveryService.processDeliveryReceipt(
                    payload.getProviderMessageId(),
                    MessageStatus.valueOf(status.toUpperCase()),
                    payload.getStatusReason());
        } else if (payload.getMessageId() != null) {
            smsDeliveryService.processDeliveryReceiptByMessageId(
                    payload.getMessageId(), status, payload.getStatusReason());
        }

        return ResponseEntity.ok(Map.of("status", "accepted"));
    }

    @Operation(summary = "Generic webhook receiver for any carrier format")
    @PostMapping(value = "/generic", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> handleGenericWebhook(
            @RequestBody Map<String, Object> payload,
            @RequestParam(defaultValue = "inbound") String type) {
        log.info("Received generic webhook of type: {}", type);

        if ("delivery".equals(type)) {
            String messageId = (String) payload.getOrDefault("messageId",
                    payload.getOrDefault("id", ""));
            String status = (String) payload.getOrDefault("status", "DELIVERED");
            String statusReason = (String) payload.getOrDefault("statusReason",
                    payload.getOrDefault("error", ""));
            String providerMsgId = (String) payload.getOrDefault("providerMessageId",
                    payload.getOrDefault("providerId", ""));

            if (!providerMsgId.isEmpty()) {
                smsDeliveryService.processDeliveryReceipt(
                        providerMsgId,
                        MessageStatus.valueOf(status.toUpperCase()),
                        statusReason);
            } else if (!messageId.isEmpty()) {
                smsDeliveryService.processDeliveryReceiptByMessageId(
                        messageId, status, statusReason);
            }
        } else {
            String from = (String) payload.getOrDefault("from",
                    payload.getOrDefault("sender", ""));
            String to = (String) payload.getOrDefault("to",
                    payload.getOrDefault("destination", ""));
            String body = (String) payload.getOrDefault("text",
                    payload.getOrDefault("body", ""));
            String providerMsgId = (String) payload.getOrDefault("providerMessageId",
                    payload.getOrDefault("providerId", ""));

            if (!from.isEmpty() && !to.isEmpty()) {
                smsInboundService.processInboundWebhook(from, to, body, providerMsgId, "generic-webhook");
            }
        }

        return ResponseEntity.ok(Map.of("status", "accepted"));
    }
}
