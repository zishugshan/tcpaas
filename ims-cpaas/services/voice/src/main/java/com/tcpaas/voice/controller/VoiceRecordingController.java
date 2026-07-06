package com.tcpaas.voice.controller;

import com.tcpaas.voice.dto.RecordingResponse;
import com.tcpaas.voice.dto.StartRecordingRequest;
import com.tcpaas.voice.service.VoiceRecordingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/voice/recordings")
@RequiredArgsConstructor
@Tag(name = "Call Recordings", description = "API for managing call recordings")
public class VoiceRecordingController {

    private final VoiceRecordingService recordingService;

    @PostMapping("/start")
    @Operation(summary = "Start recording a call")
    public ResponseEntity<RecordingResponse> startRecording(
            @Valid @RequestBody StartRecordingRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Org-Id") String orgId,
            @RequestHeader("X-Project-Id") String projectId) {
        RecordingResponse response = recordingService.startRecording(request, tenantId, orgId, projectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/stop")
    @Operation(summary = "Stop a recording")
    public ResponseEntity<RecordingResponse> stopRecording(@PathVariable String id) {
        return ResponseEntity.ok(recordingService.stopRecording(id));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get recording details")
    public ResponseEntity<RecordingResponse> getRecording(@PathVariable String id) {
        return ResponseEntity.ok(recordingService.getRecording(id));
    }

    @GetMapping("/by-call/{callId}")
    @Operation(summary = "Get recordings for a call")
    public ResponseEntity<List<RecordingResponse>> getRecordingsByCall(@PathVariable String callId) {
        return ResponseEntity.ok(recordingService.getRecordingsByCall(callId));
    }
}
