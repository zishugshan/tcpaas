package com.imscpaas.sms.controller;

import com.imscpaas.sms.dto.*;
import com.imscpaas.sms.mapper.SmsMapper;
import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.model.SmsCampaign;
import com.imscpaas.sms.model.SmsMessage;
import com.imscpaas.sms.repository.SmsMessageRepository;
import com.imscpaas.sms.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/sms")
@RequiredArgsConstructor
@Tag(name = "SMS Management", description = "Endpoints for sending, receiving, and managing SMS messages")
public class SmsController {

    private final SmsSendService smsSendService;
    private final SmsBulkService smsBulkService;
    private final SmsScheduleService smsScheduleService;
    private final SmsTemplateService smsTemplateService;
    private final SmsCampaignService smsCampaignService;
    private final SmsMessageRepository messageRepository;
    private final SmsMapper smsMapper;

    @Operation(summary = "Send a single SMS message")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Message sent successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "402", description = "Insufficient balance", content = @Content),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded", content = @Content)
    })
    @PostMapping(value = "/send", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SendSmsResponse> sendSms(
            @Valid @RequestBody SendSmsRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Organization-Id") String organizationId) {
        SendSmsResponse response = smsSendService.sendSms(request, tenantId, organizationId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Send bulk SMS messages")
    @PostMapping(value = "/send-bulk", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SendBulkSmsResponse> sendBulkSms(
            @Valid @RequestBody SendBulkSmsRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Organization-Id") String organizationId) {
        SendBulkSmsResponse response = smsBulkService.sendBulk(request, tenantId, organizationId).join();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Schedule an SMS message for future delivery")
    @PostMapping(value = "/schedule", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ScheduleSmsResponse> scheduleSms(
            @Valid @RequestBody ScheduleSmsRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Organization-Id") String organizationId) {
        ScheduleSmsResponse response = smsScheduleService.scheduleSms(request, tenantId, organizationId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Get message details by ID")
    @GetMapping(value = "/messages/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SmsMessageResponse> getMessage(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        SmsMessage message = messageRepository.findById(id)
                .filter(m -> m.getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Message not found: " + id));
        return ResponseEntity.ok(smsMapper.toMessageResponse(message));
    }

    @Operation(summary = "List messages with pagination and filtering")
    @GetMapping(value = "/messages", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MessageListResponse> listMessages(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam(required = false) String organizationId,
            @RequestParam(required = false) MessageStatus status,
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) Instant startDate,
            @RequestParam(required = false) Instant endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc") ?
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<SmsMessage> messages;
        if (status != null && startDate != null && endDate != null && organizationId != null) {
            messages = messageRepository.findByTenantOrgStatusAndDateRange(
                    tenantId, organizationId, status, startDate, endDate, pageable);
        } else if (startDate != null && endDate != null) {
            messages = messageRepository.findByTenantIdAndDateRange(tenantId, startDate, endDate, pageable);
        } else if (status != null) {
            messages = messageRepository.findByTenantIdAndStatus(tenantId, status, pageable);
        } else if (direction != null) {
            messages = messageRepository.findByTenantIdAndDirection(tenantId, direction, pageable);
        } else if (organizationId != null) {
            messages = messageRepository.findByTenantIdAndOrganizationId(tenantId, organizationId, pageable);
        } else {
            messages = messageRepository.findByTenantId(tenantId, pageable);
        }

        List<SmsMessageResponse> messageResponses = messages.getContent()
                .stream()
                .map(smsMapper::toMessageResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(MessageListResponse.builder()
                .messages(messageResponses)
                .page(messages.getNumber())
                .size(messages.getSize())
                .totalElements(messages.getTotalElements())
                .totalPages(messages.getTotalPages())
                .first(messages.isFirst())
                .last(messages.isLast())
                .build());
    }

    @Operation(summary = "Get delivery status of a message")
    @GetMapping(value = "/delivery-status/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DeliveryStatusResponse> getDeliveryStatus(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        SmsMessage message = messageRepository.findById(id)
                .filter(m -> m.getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Message not found: " + id));
        return ResponseEntity.ok(smsMapper.toDeliveryStatusResponse(message));
    }

    @Operation(summary = "List incoming messages")
    @GetMapping(value = "/incoming", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<IncomingMessageResponse>> getIncomingMessages(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<SmsMessage> messages = messageRepository.findByTenantIdAndDirection(tenantId, "INBOUND", pageable);
        List<IncomingMessageResponse> responses = messages.getContent()
                .stream()
                .map(smsMapper::toIncomingMessageResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @Operation(summary = "Create a message template")
    @PostMapping(value = "/templates", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TemplateResponse> createTemplate(
            @Valid @RequestBody CreateTemplateRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Organization-Id") String organizationId) {
        TemplateResponse response = smsTemplateService.createTemplate(request, tenantId, organizationId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "List all templates")
    @GetMapping(value = "/templates", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<TemplateResponse>> getTemplates(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam(required = false) String organizationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Page<TemplateResponse> templates = smsTemplateService.getTemplates(
                tenantId, organizationId, page, size, sortBy, sortDir);
        return ResponseEntity.ok(templates);
    }

    @Operation(summary = "Get a template by ID")
    @GetMapping(value = "/templates/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TemplateResponse> getTemplate(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        TemplateResponse response = smsTemplateService.getTemplate(id, tenantId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update a template")
    @PutMapping(value = "/templates/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TemplateResponse> updateTemplate(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTemplateRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        TemplateResponse response = smsTemplateService.updateTemplate(id, request, tenantId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete a template")
    @DeleteMapping(value = "/templates/{id}")
    public ResponseEntity<Void> deleteTemplate(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        smsTemplateService.deleteTemplate(id, tenantId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Create a campaign")
    @PostMapping(value = "/campaigns", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CampaignResponse> createCampaign(
            @Valid @RequestBody CreateCampaignRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Organization-Id") String organizationId) {
        CampaignResponse response = smsCampaignService.createCampaign(request, tenantId, organizationId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "List all campaigns")
    @GetMapping(value = "/campaigns", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<CampaignResponse>> getCampaigns(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam(required = false) String organizationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Page<CampaignResponse> campaigns = smsCampaignService.getCampaigns(
                tenantId, organizationId, page, size, sortBy, sortDir);
        return ResponseEntity.ok(campaigns);
    }

    @Operation(summary = "Get a campaign by ID")
    @GetMapping(value = "/campaigns/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CampaignResponse> getCampaign(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        CampaignResponse response = smsCampaignService.getCampaign(id, tenantId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Start a campaign")
    @PostMapping(value = "/campaigns/{id}/start")
    public ResponseEntity<CampaignResponse> startCampaign(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        CampaignResponse response = smsCampaignService.startCampaign(id, tenantId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Pause a running campaign")
    @PostMapping(value = "/campaigns/{id}/pause")
    public ResponseEntity<CampaignResponse> pauseCampaign(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        CampaignResponse response = smsCampaignService.pauseCampaign(id, tenantId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Cancel a campaign")
    @PostMapping(value = "/campaigns/{id}/cancel")
    public ResponseEntity<CampaignResponse> cancelCampaign(
            @PathVariable UUID id,
            @RequestHeader("X-Tenant-Id") String tenantId) {
        CampaignResponse response = smsCampaignService.cancelCampaign(id, tenantId);
        return ResponseEntity.ok(response);
    }
}
