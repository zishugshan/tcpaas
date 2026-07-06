package com.tcpaas.voice.controller;

import com.tcpaas.voice.dto.IvrFlowRequest;
import com.tcpaas.voice.dto.IvrFlowResponse;
import com.tcpaas.voice.service.VoiceIvrService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/voice/ivr-flows")
@RequiredArgsConstructor
@Tag(name = "IVR Flows", description = "API for managing IVR flow configurations")
public class VoiceIvrController {

    private final VoiceIvrService ivrService;

    @PostMapping
    @Operation(summary = "Create a new IVR flow")
    public ResponseEntity<IvrFlowResponse> createIvrFlow(
            @Valid @RequestBody IvrFlowRequest request,
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader("X-Org-Id") String orgId,
            @RequestHeader("X-Project-Id") String projectId) {
        IvrFlowResponse response = ivrService.createIvrFlow(request, tenantId, orgId, projectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List all IVR flows")
    public ResponseEntity<List<IvrFlowResponse>> getAllIvrFlows(
            @RequestHeader("X-Tenant-Id") String tenantId) {
        return ResponseEntity.ok(ivrService.getAllIvrFlows(tenantId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get IVR flow by ID")
    public ResponseEntity<IvrFlowResponse> getIvrFlow(@PathVariable String id) {
        return ResponseEntity.ok(ivrService.getIvrFlow(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an IVR flow")
    public ResponseEntity<IvrFlowResponse> updateIvrFlow(
            @PathVariable String id,
            @Valid @RequestBody IvrFlowRequest request) {
        return ResponseEntity.ok(ivrService.updateIvrFlow(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an IVR flow")
    public ResponseEntity<Void> deleteIvrFlow(@PathVariable String id) {
        ivrService.deleteIvrFlow(id);
        return ResponseEntity.noContent().build();
    }
}
