package com.tcpaas.voice.controller;

import com.tcpaas.voice.dto.*;
import com.tcpaas.voice.model.CallDirection;
import com.tcpaas.voice.model.VoiceCallStatus;
import com.tcpaas.voice.service.VoiceCallService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/voice/calls")
@RequiredArgsConstructor
@Tag(name = "Voice Calls", description = "API for managing voice calls")
public class VoiceCallController {

    private final VoiceCallService voiceCallService;

    @PostMapping
    @Operation(summary = "Create a new outbound voice call")
    public ResponseEntity<CreateCallResponse> createCall(
            @Valid @RequestBody CreateCallRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Org-Id") String orgId,
            @RequestHeader("X-Project-Id") String projectId) {
        CreateCallResponse response = voiceCallService.createCall(request, tenantId, orgId, projectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/sip")
    @Operation(summary = "Create a SIP outbound call")
    public ResponseEntity<CreateCallResponse> createSipCall(
            @Valid @RequestBody CreateCallRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Org-Id") String orgId,
            @RequestHeader("X-Project-Id") String projectId) {
        CreateCallResponse response = voiceCallService.createCall(request, tenantId, orgId, projectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/end")
    @Operation(summary = "End an active voice call")
    public ResponseEntity<Void> endCall(
            @PathVariable String id,
            @Valid @RequestBody(required = false) EndCallRequest request) {
        voiceCallService.endCall(id, request != null ? request.getReason() : null);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/mute")
    @Operation(summary = "Mute or unmute a call")
    public ResponseEntity<Void> muteCall(
            @PathVariable String id,
            @Valid @RequestBody MuteRequest request) {
        voiceCallService.muteCall(id, request.getMute());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/hold")
    @Operation(summary = "Hold or unhold a call")
    public ResponseEntity<Void> holdCall(
            @PathVariable String id,
            @Valid @RequestBody HoldRequest request) {
        voiceCallService.holdCall(id, request.getHold());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/transfer")
    @Operation(summary = "Transfer a call to another number")
    public ResponseEntity<Void> transferCall(
            @PathVariable String id,
            @Valid @RequestBody TransferRequest request) {
        voiceCallService.transferCall(id, request.getTarget(), request.getTransferType(), request.getSipHeaders());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get call details by ID")
    public ResponseEntity<CallResponse> getCall(@PathVariable String id) {
        return ResponseEntity.ok(voiceCallService.getCall(id));
    }

    @GetMapping
    @Operation(summary = "List calls with filters")
    public ResponseEntity<List<CallResponse>> getAllCalls(
            @RequestHeader(value = "X-Tenant-Id", required = false) String tenantId,
            @RequestParam(required = false) String orgId,
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) VoiceCallStatus status,
            @RequestParam(required = false) CallDirection direction,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) String fromNumber,
            @RequestParam(required = false) String toNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder) {
        Sort sort = Sort.by(Sort.Direction.fromString(sortOrder), sortBy);
        List<CallResponse> calls = voiceCallService.getAllCalls(
                tenantId, orgId, projectId, status, direction,
                from, to, fromNumber, toNumber, PageRequest.of(page, size, sort));
        return ResponseEntity.ok(calls);
    }
}
