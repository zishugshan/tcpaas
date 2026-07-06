package com.tcpaas.voice.service;

import com.tcpaas.voice.dto.*;
import com.tcpaas.voice.event.VoiceEventPublisher;
import com.tcpaas.voice.exception.*;
import com.tcpaas.voice.ims.ImsCallClient;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.*;
import com.tcpaas.voice.repository.VoiceCallRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceCallService {

    private final VoiceCallRepository callRepository;
    private final VoiceMapper voiceMapper;
    private final ImsCallClient imsCallClient;
    private final VoiceEventPublisher eventPublisher;
    private final VoiceWebhookService webhookService;
    private final VoiceRateLimiter rateLimiter;
    private final VoiceCostCalculator costCalculator;
    private final ImsCallClient imsClient;
    private final VoiceWebSocketService webSocketService;

    private static final Set<VoiceCallStatus> END_STATES = Set.of(
            VoiceCallStatus.COMPLETED, VoiceCallStatus.FAILED,
            VoiceCallStatus.CANCELLED, VoiceCallStatus.REJECTED,
            VoiceCallStatus.NO_ANSWER, VoiceCallStatus.BUSY,
            VoiceCallStatus.TIMEOUT
    );

    private static final Map<VoiceCallStatus, Set<VoiceCallStatus>> STATE_TRANSITIONS = Map.of(
            VoiceCallStatus.QUEUED, Set.of(VoiceCallStatus.INITIATING, VoiceCallStatus.FAILED, VoiceCallStatus.CANCELLED),
            VoiceCallStatus.INITIATING, Set.of(VoiceCallStatus.RINGING, VoiceCallStatus.FAILED, VoiceCallStatus.CANCELLED, VoiceCallStatus.TIMEOUT),
            VoiceCallStatus.RINGING, Set.of(VoiceCallStatus.IN_PROGRESS, VoiceCallStatus.NO_ANSWER, VoiceCallStatus.BUSY, VoiceCallStatus.CANCELLED, VoiceCallStatus.TIMEOUT, VoiceCallStatus.FAILED),
            VoiceCallStatus.IN_PROGRESS, Set.of(VoiceCallStatus.COMPLETED, VoiceCallStatus.FAILED, VoiceCallStatus.HELD, VoiceCallStatus.MUTED, VoiceCallStatus.TRANSFERRING, VoiceCallStatus.CONFERENCE_JOINED),
            VoiceCallStatus.HELD, Set.of(VoiceCallStatus.IN_PROGRESS, VoiceCallStatus.COMPLETED, VoiceCallStatus.FAILED),
            VoiceCallStatus.MUTED, Set.of(VoiceCallStatus.IN_PROGRESS, VoiceCallStatus.COMPLETED, VoiceCallStatus.FAILED),
            VoiceCallStatus.TRANSFERRING, Set.of(VoiceCallStatus.IN_PROGRESS, VoiceCallStatus.COMPLETED, VoiceCallStatus.FAILED),
            VoiceCallStatus.CONFERENCE_JOINED, Set.of(VoiceCallStatus.IN_PROGRESS, VoiceCallStatus.COMPLETED, VoiceCallStatus.FAILED)
    );

    @Transactional
    @CircuitBreaker(name = "voiceCallService", fallbackMethod = "createCallFallback")
    @Retry(name = "voiceCallService")
    public CreateCallResponse createCall(CreateCallRequest request, String tenantId, String orgId, String projectId) {
        rateLimiter.checkRateLimit(tenantId);

        VoiceCall voiceCall = voiceMapper.toVoiceCall(request);
        voiceCall.setTenantId(tenantId);
        voiceCall.setOrgId(orgId);
        voiceCall.setProjectId(projectId);
        voiceCall.setDirection(CallDirection.OUTBOUND);
        voiceCall.setStatus(VoiceCallStatus.QUEUED);

        if (request.getSipHeaders() != null) {
            voiceCall.setSipHeadersFromMap(request.getSipHeaders());
        }
        if (request.getCustomHeaders() != null) {
            try {
                voiceCall.setCustomHeaders(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getCustomHeaders()));
            } catch (Exception e) {
                log.warn("Failed to serialize custom headers", e);
            }
        }
        if (request.getMetadata() != null) {
            try {
                voiceCall.setCallMetadata(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getMetadata()));
            } catch (Exception e) {
                log.warn("Failed to serialize metadata", e);
            }
        }

        voiceCall = callRepository.save(voiceCall);
        log.info("Created voice call: callId={}, from={}, to={}", voiceCall.getCallId(), request.getFrom(), request.getTo());

        initiateCall(voiceCall);

        return CreateCallResponse.builder()
                .callId(voiceCall.getCallId())
                .status(voiceCall.getStatus().name())
                .sessionId(voiceCall.getSessionId())
                .sipTrunkId(voiceCall.getSipTrunkId())
                .createdAt(voiceCall.getCreatedAt())
                .message("Call created and initiating")
                .build();
    }

    private void initiateCall(VoiceCall voiceCall) {
        transitionState(voiceCall, VoiceCallStatus.INITIATING);

        try {
            String sessionId = imsCallClient.initiateCall(
                    voiceCall.getFromNumber(),
                    voiceCall.getToNumber(),
                    voiceCall.getSipTrunkId(),
                    voiceCall.getSipHeadersMap(),
                    30
            );
            voiceCall.setSessionId(sessionId);
            voiceCall.setCallSipId(sessionId);
            transitionState(voiceCall, VoiceCallStatus.RINGING);

            eventPublisher.publishCallStateEvent(
                    voiceCall.getCallId(), voiceCall.getTenantId(),
                    voiceCall.getOrgId(), voiceCall.getProjectId(),
                    voiceCall.getFromNumber(), voiceCall.getToNumber(),
                    VoiceCallStatus.INITIATING.name(), VoiceCallStatus.RINGING.name(),
                    Map.of("sessionId", sessionId)
            );
        } catch (Exception e) {
            voiceCall.setErrorMessage(e.getMessage());
            transitionState(voiceCall, VoiceCallStatus.FAILED);
            log.error("Failed to initiate call {}: {}", voiceCall.getCallId(), e.getMessage());
        }
    }

    @Transactional
    public void updateCallStatus(String callId, VoiceCallStatus newStatus, Map<String, Object> metadata) {
        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        VoiceCallStatus oldStatus = voiceCall.getStatus();
        transitionState(voiceCall, newStatus);

        if (newStatus == VoiceCallStatus.IN_PROGRESS && voiceCall.getAnsweredAt() == null) {
            voiceCall.setAnsweredAt(Instant.now());
        }

        if (END_STATES.contains(newStatus)) {
            voiceCall.setEndedAt(Instant.now());
            if (voiceCall.getAnsweredAt() != null) {
                voiceCall.setDuration(Duration.between(voiceCall.getAnsweredAt(), voiceCall.getEndedAt()));
                voiceCall.setBillingDurationSeconds(calculateBillingSeconds(voiceCall.getDuration()));
                voiceCall.setCost(costCalculator.calculateCost(voiceCall.getDuration(), voiceCall.getRatePerMinute()));
            }
            generateCdr(voiceCall);
        }

        if (metadata != null && metadata.containsKey("errorMessage")) {
            voiceCall.setErrorMessage((String) metadata.get("errorMessage"));
        }

        callRepository.save(voiceCall);

        eventPublisher.publishCallStateEvent(
                voiceCall.getCallId(), voiceCall.getTenantId(),
                voiceCall.getOrgId(), voiceCall.getProjectId(),
                voiceCall.getFromNumber(), voiceCall.getToNumber(),
                oldStatus.name(), newStatus.name(),
                metadata
        );

        webSocketService.broadcastCallEvent(voiceCall.getCallId(), newStatus.name(), oldStatus.name(), metadata);
        webhookService.fireCallStatusWebhook(voiceCall);
    }

    @Transactional
    @CircuitBreaker(name = "voiceCallService")
    public void endCall(String callId, String reason) {
        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        if (END_STATES.contains(voiceCall.getStatus())) {
            log.warn("Call {} already in end state: {}", callId, voiceCall.getStatus());
            return;
        }

        if (voiceCall.getSessionId() != null) {
            imsCallClient.endCall(voiceCall.getSessionId(), callId);
        }

        Map<String, Object> metadata = new HashMap<>();
        if (reason != null) metadata.put("reason", reason);
        updateCallStatus(callId, VoiceCallStatus.COMPLETED, metadata);
    }

    @Transactional
    @CircuitBreaker(name = "voiceCallService")
    public void muteCall(String callId, boolean mute) {
        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        if (voiceCall.getStatus() != VoiceCallStatus.IN_PROGRESS && voiceCall.getStatus() != VoiceCallStatus.MUTED) {
            throw new InvalidCallStateException(callId, voiceCall.getStatus().name(), "mute");
        }

        if (voiceCall.getSessionId() != null) {
            imsCallClient.muteCall(voiceCall.getSessionId(), mute);
        }

        VoiceCallStatus newStatus = mute ? VoiceCallStatus.MUTED : VoiceCallStatus.IN_PROGRESS;
        Map<String, Object> metadata = Map.of("muted", mute);
        updateCallStatus(callId, newStatus, metadata);
    }

    @Transactional
    @CircuitBreaker(name = "voiceCallService")
    public void holdCall(String callId, boolean hold) {
        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        if (voiceCall.getStatus() != VoiceCallStatus.IN_PROGRESS && voiceCall.getStatus() != VoiceCallStatus.HELD) {
            throw new InvalidCallStateException(callId, voiceCall.getStatus().name(), "hold");
        }

        if (voiceCall.getSessionId() != null) {
            imsCallClient.holdCall(voiceCall.getSessionId(), hold);
        }

        VoiceCallStatus newStatus = hold ? VoiceCallStatus.HELD : VoiceCallStatus.IN_PROGRESS;
        Map<String, Object> metadata = Map.of("held", hold);
        updateCallStatus(callId, newStatus, metadata);
    }

    @Transactional
    @CircuitBreaker(name = "voiceCallService")
    public void transferCall(String callId, String target, String transferType, Map<String, String> sipHeaders) {
        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        if (voiceCall.getStatus() != VoiceCallStatus.IN_PROGRESS) {
            throw new InvalidCallStateException(callId, voiceCall.getStatus().name(), "transfer");
        }

        transitionState(voiceCall, VoiceCallStatus.TRANSFERRING);

        if (voiceCall.getSessionId() != null) {
            String newSessionId = imsCallClient.transferCall(
                    voiceCall.getSessionId(), target,
                    transferType != null ? transferType : "blind",
                    sipHeaders != null ? sipHeaders : Map.of()
            );
            voiceCall.setSessionId(newSessionId);
        }

        voiceCall.setToNumber(target);
        transitionState(voiceCall, VoiceCallStatus.IN_PROGRESS);
        callRepository.save(voiceCall);

        eventPublisher.publishCallStateEvent(
                voiceCall.getCallId(), voiceCall.getTenantId(),
                voiceCall.getOrgId(), voiceCall.getProjectId(),
                voiceCall.getFromNumber(), voiceCall.getToNumber(),
                VoiceCallStatus.TRANSFERRING.name(), VoiceCallStatus.IN_PROGRESS.name(),
                Map.of("target", target, "transferType", transferType)
        );
    }

    public CallResponse getCall(String callId) {
        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));
        return voiceMapper.toCallResponse(voiceCall);
    }

    public List<CallResponse> getAllCalls(String tenantId, String orgId, String projectId,
                                          VoiceCallStatus status, CallDirection direction,
                                          Instant from, Instant to, String fromNumber, String toNumber,
                                          Pageable pageable) {
        Specification<VoiceCall> spec = Specification.where(null);

        if (tenantId != null) spec = spec.and(VoiceCallRepository.byTenantId(tenantId));
        if (orgId != null) spec = spec.and(VoiceCallRepository.byOrgId(orgId));
        if (projectId != null) spec = spec.and(VoiceCallRepository.byProjectId(projectId));
        if (status != null) spec = spec.and(VoiceCallRepository.byStatus(status));
        if (direction != null) spec = spec.and(VoiceCallRepository.byDirection(direction));
        if (from != null && to != null) spec = spec.and(VoiceCallRepository.byDateRange(from, to));
        if (fromNumber != null) spec = spec.and(VoiceCallRepository.byFromNumber(fromNumber));
        if (toNumber != null) spec = spec.and(VoiceCallRepository.byToNumber(toNumber));

        Page<VoiceCall> page = callRepository.findAll(spec, pageable);
        return page.stream().map(voiceMapper::toCallResponse).collect(Collectors.toList());
    }

    @Transactional
    public void handleInboundCall(String from, String to, String sipTrunkId,
                                  Map<String, String> sipHeaders, String sessionId) {
        VoiceCall voiceCall = VoiceCall.builder()
                .callId("VC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .tenantId("default")
                .orgId("default")
                .projectId("default")
                .fromNumber(from)
                .toNumber(to)
                .direction(CallDirection.INBOUND)
                .status(VoiceCallStatus.RINGING)
                .sipTrunkId(sipTrunkId)
                .sessionId(sessionId)
                .build();

        if (sipHeaders != null) {
            voiceCall.setSipHeadersFromMap(sipHeaders);
        }

        voiceCall = callRepository.save(voiceCall);
        log.info("Inbound call received: callId={}, from={}, to={}", voiceCall.getCallId(), from, to);

        eventPublisher.publishCallStateEvent(
                voiceCall.getCallId(), voiceCall.getTenantId(),
                voiceCall.getOrgId(), voiceCall.getProjectId(),
                from, to, "INITIATING", "RINGING",
                Map.of("sipTrunkId", sipTrunkId, "sessionId", sessionId)
        );

        webSocketService.broadcastCallEvent(voiceCall.getCallId(), "RINGING", "INITIATING", null);
    }

    private void transitionState(VoiceCall call, VoiceCallStatus newState) {
        VoiceCallStatus currentState = call.getStatus();
        Set<VoiceCallStatus> allowed = STATE_TRANSITIONS.get(currentState);
        if (allowed == null || !allowed.contains(newState)) {
            if (!END_STATES.contains(currentState) || !END_STATES.contains(newState)) {
                log.warn("State transition ignored: {} -> {} for call {} (allowed from {})",
                        currentState, newState, call.getCallId(), allowed);
                return;
            }
        }
        call.setStatus(newState);
    }

    private void generateCdr(VoiceCall voiceCall) {
        Map<String, Object> cdrData = new HashMap<>();
        cdrData.put("callId", voiceCall.getCallId());
        cdrData.put("tenantId", voiceCall.getTenantId());
        cdrData.put("orgId", voiceCall.getOrgId());
        cdrData.put("projectId", voiceCall.getProjectId());
        cdrData.put("from", voiceCall.getFromNumber());
        cdrData.put("to", voiceCall.getToNumber());
        cdrData.put("direction", voiceCall.getDirection().name());
        cdrData.put("status", voiceCall.getStatus().name());
        cdrData.put("duration", voiceCall.getDuration() != null ? voiceCall.getDuration().getSeconds() : 0);
        cdrData.put("billingDuration", voiceCall.getBillingDurationSeconds());
        cdrData.put("cost", voiceCall.getCost());
        cdrData.put("sipTrunkId", voiceCall.getSipTrunkId());
        cdrData.put("startedAt", voiceCall.getCreatedAt().toString());
        cdrData.put("answeredAt", voiceCall.getAnsweredAt() != null ? voiceCall.getAnsweredAt().toString() : null);
        cdrData.put("endedAt", voiceCall.getEndedAt() != null ? voiceCall.getEndedAt().toString() : null);

        eventPublisher.publishCdrEvent(voiceCall.getCallId(), voiceCall.getTenantId(), cdrData);
        log.info("CDR generated for call {}: duration={}s, cost={}",
                voiceCall.getCallId(), cdrData.get("duration"), cdrData.get("cost"));
    }

    private int calculateBillingSeconds(Duration duration) {
        if (duration == null) return 0;
        long seconds = duration.getSeconds();
        return (int) Math.max(1, (seconds + 59) / 60) * 60;
    }

    public CreateCallResponse createCallFallback(CreateCallRequest request, String tenantId,
                                                  String orgId, String projectId, Throwable t) {
        log.error("Fallback for createCall: {}", t.getMessage());
        return CreateCallResponse.builder()
                .callId(null)
                .status("FAILED")
                .message("Service temporarily unavailable: " + t.getMessage())
                .build();
    }
}
