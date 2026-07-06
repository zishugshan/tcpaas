package com.tcpaas.voice.service;

import com.tcpaas.voice.dto.RecordingResponse;
import com.tcpaas.voice.dto.StartRecordingRequest;
import com.tcpaas.voice.event.VoiceEventPublisher;
import com.tcpaas.voice.exception.RecordingNotFoundException;
import com.tcpaas.voice.exception.VoiceCallNotFoundException;
import com.tcpaas.voice.ims.ImsCallClient;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.CallRecording;
import com.tcpaas.voice.model.RecordingStatus;
import com.tcpaas.voice.model.VoiceCall;
import com.tcpaas.voice.repository.CallRecordingRepository;
import com.tcpaas.voice.repository.VoiceCallRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceRecordingService {

    private final CallRecordingRepository recordingRepository;
    private final VoiceCallRepository callRepository;
    private final ImsCallClient imsCallClient;
    private final VoiceMapper voiceMapper;
    private final VoiceEventPublisher eventPublisher;
    private final VoiceWebhookService webhookService;

    @Transactional
    @CircuitBreaker(name = "voiceRecordingService")
    public RecordingResponse startRecording(StartRecordingRequest request, String tenantId, String orgId, String projectId) {
        VoiceCall voiceCall = callRepository.findByCallId(request.getCallId())
                .orElseThrow(() -> new VoiceCallNotFoundException(request.getCallId()));

        CallRecording recording = voiceMapper.toCallRecording(request);
        recording.setCallId(request.getCallId());
        recording.setTenantId(tenantId);
        recording.setOrgId(orgId);
        recording.setProjectId(projectId);
        recording.setStatus(RecordingStatus.INITIATING);

        if (request.getFormat() == null) recording.setFormat("wav");
        if (request.getStereo() == null) recording.setStereo(false);
        if (request.getRecordingType() == null) recording.setRecordingType("full");

        recording = recordingRepository.save(recording);
        log.info("Recording initiated: recordingId={}, callId={}", recording.getRecordingId(), request.getCallId());

        if (voiceCall.getSessionId() != null) {
            boolean started = imsCallClient.startRecording(voiceCall.getSessionId());
            if (started) {
                recording.setStatus(RecordingStatus.RECORDING);
                recording.setStartedAt(Instant.now());
                recording.setMediaServerId("media-srv-1");
            } else {
                recording.setStatus(RecordingStatus.FAILED);
                recording.setErrorMessage("Media server failed to start recording");
            }
        } else {
            recording.setStatus(RecordingStatus.FAILED);
            recording.setErrorMessage("No active session for call");
        }

        recording = recordingRepository.save(recording);

        voiceCall.setRecordingId(recording.getRecordingId());
        callRepository.save(voiceCall);

        eventPublisher.publishRecordingEvent(
                recording.getCallId(), recording.getRecordingId(),
                recording.getStatus().name(), Map.of("recordingId", recording.getRecordingId())
        );

        return voiceMapper.toRecordingResponse(recording);
    }

    @Transactional
    @CircuitBreaker(name = "voiceRecordingService")
    public RecordingResponse stopRecording(String recordingId) {
        CallRecording recording = recordingRepository.findByRecordingId(recordingId)
                .orElseThrow(() -> new RecordingNotFoundException(recordingId));

        if (recording.getStatus() == RecordingStatus.STOPPED || recording.getStatus() == RecordingStatus.COMPLETED) {
            log.warn("Recording {} already stopped", recordingId);
            return voiceMapper.toRecordingResponse(recording);
        }

        VoiceCall voiceCall = callRepository.findByCallId(recording.getCallId()).orElse(null);
        if (voiceCall != null && voiceCall.getSessionId() != null) {
            imsCallClient.stopRecording(voiceCall.getSessionId());
        }

        recording.setStatus(RecordingStatus.STOPPED);
        recording.setStoppedAt(Instant.now());

        if (recording.getStartedAt() != null) {
            recording.setDuration(Duration.between(recording.getStartedAt(), recording.getStoppedAt()));
        }

        recording.setStatus(RecordingStatus.COMPLETED);
        recording.setFileUrl("https://media.tcpaas.com/recordings/" + recording.getRecordingId() + "." + recording.getFormat());
        recording.setFileName(recording.getRecordingId() + "." + recording.getFormat());

        recording = recordingRepository.save(recording);
        log.info("Recording completed: recordingId={}, duration={}", recordingId, recording.getDuration());

        eventPublisher.publishRecordingEvent(
                recording.getCallId(), recording.getRecordingId(),
                recording.getStatus().name(), Map.of("fileUrl", recording.getFileUrl(), "duration", recording.getDuration())
        );

        webhookService.fireRecordingStatusWebhook(recording);

        return voiceMapper.toRecordingResponse(recording);
    }

    public RecordingResponse getRecording(String recordingId) {
        CallRecording recording = recordingRepository.findByRecordingId(recordingId)
                .orElseThrow(() -> new RecordingNotFoundException(recordingId));
        return voiceMapper.toRecordingResponse(recording);
    }

    public List<RecordingResponse> getRecordingsByCall(String callId) {
        return voiceMapper.toRecordingResponseList(recordingRepository.findByCallId(callId));
    }

    public List<RecordingResponse> getRecordingsByTenant(String tenantId) {
        return voiceMapper.toRecordingResponseList(recordingRepository.findByTenantId(tenantId));
    }
}
