package com.tcpaas.voice.controller;

import com.tcpaas.voice.dto.ConferenceResponse;
import com.tcpaas.voice.dto.CreateConferenceRequest;
import com.tcpaas.voice.dto.JoinConferenceRequest;
import com.tcpaas.voice.dto.MuteRequest;
import com.tcpaas.voice.service.VoiceConferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/voice/conferences")
@RequiredArgsConstructor
@Tag(name = "Conferences", description = "API for managing voice conferences")
public class VoiceConferenceController {

    private final VoiceConferenceService conferenceService;

    @PostMapping
    @Operation(summary = "Create a new conference")
    public ResponseEntity<ConferenceResponse> createConference(
            @Valid @RequestBody CreateConferenceRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Org-Id") String orgId,
            @RequestHeader("X-Project-Id") String projectId) {
        ConferenceResponse response = conferenceService.createConference(request, tenantId, orgId, projectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/join")
    @Operation(summary = "Join a call to a conference")
    public ResponseEntity<ConferenceResponse> joinConference(
            @PathVariable String id,
            @Valid @RequestBody JoinConferenceRequest request) {
        return ResponseEntity.ok(conferenceService.joinConference(id, request));
    }

    @PostMapping("/{id}/leave")
    @Operation(summary = "Leave a conference")
    public ResponseEntity<ConferenceResponse> leaveConference(
            @PathVariable String id,
            @RequestParam String callId) {
        return ResponseEntity.ok(conferenceService.leaveConference(id, callId));
    }

    @PostMapping("/{id}/mute")
    @Operation(summary = "Mute/unmute a participant in a conference")
    public ResponseEntity<Void> muteParticipant(
            @PathVariable String id,
            @Valid @RequestBody MuteRequest request) {
        conferenceService.muteParticipant(id, request.getCallId(), request.getMute());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get conference details")
    public ResponseEntity<ConferenceResponse> getConference(@PathVariable String id) {
        return ResponseEntity.ok(conferenceService.getConference(id));
    }
}
