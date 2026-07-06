package com.tcpaas.voice.service;

import com.tcpaas.voice.dto.ConferenceResponse;
import com.tcpaas.voice.dto.CreateConferenceRequest;
import com.tcpaas.voice.dto.JoinConferenceRequest;
import com.tcpaas.voice.event.VoiceEventPublisher;
import com.tcpaas.voice.exception.ConferenceNotFoundException;
import com.tcpaas.voice.exception.VoiceCallNotFoundException;
import com.tcpaas.voice.ims.ImsCallClient;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.*;
import com.tcpaas.voice.repository.ConferenceParticipantRepository;
import com.tcpaas.voice.repository.ConferenceRepository;
import com.tcpaas.voice.repository.VoiceCallRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceConferenceService {

    private final ConferenceRepository conferenceRepository;
    private final ConferenceParticipantRepository participantRepository;
    private final VoiceCallRepository callRepository;
    private final ImsCallClient imsCallClient;
    private final VoiceMapper voiceMapper;
    private final VoiceEventPublisher eventPublisher;

    @Transactional
    @CircuitBreaker(name = "voiceConferenceService")
    public ConferenceResponse createConference(CreateConferenceRequest request, String tenantId,
                                                String orgId, String projectId) {
        Conference conference = voiceMapper.toConference(request);
        conference.setTenantId(tenantId);
        conference.setOrgId(orgId);
        conference.setProjectId(projectId);
        conference.setStatus(ConferenceStatus.CREATED);

        String confSipUri = imsCallClient.createConference(
                conference.getConferenceId(), request.getName(),
                request.getMaxParticipants() != null ? request.getMaxParticipants() : 50
        );
        conference.setConferenceSipUri(confSipUri);

        conference = conferenceRepository.save(conference);
        log.info("Conference created: conferenceId={}, name={}", conference.getConferenceId(), request.getName());

        eventPublisher.publishCallStateEvent(
                conference.getConferenceId(), tenantId, orgId, projectId,
                null, null, "CREATED", "CREATED",
                Map.of("name", request.getName(), "conferenceSipUri", confSipUri)
        );

        return buildConferenceResponse(conference);
    }

    @Transactional
    @CircuitBreaker(name = "voiceConferenceService")
    public ConferenceResponse joinConference(String conferenceId, JoinConferenceRequest request) {
        Conference conference = conferenceRepository.findByConferenceId(conferenceId)
                .orElseThrow(() -> new ConferenceNotFoundException(conferenceId));

        VoiceCall voiceCall = callRepository.findByCallId(request.getCallId())
                .orElseThrow(() -> new VoiceCallNotFoundException(request.getCallId()));

        if (conference.getStatus() == ConferenceStatus.COMPLETED) {
            throw new IllegalStateException("Conference " + conferenceId + " is already completed");
        }

        long currentParticipants = participantRepository.countByConferenceIdAndIsActive(conferenceId, true);
        if (conference.getMaxParticipants() != null && currentParticipants >= conference.getMaxParticipants()) {
            throw new IllegalStateException("Conference " + conferenceId + " is full");
        }

        if (conference.getPinCode() != null && !conference.getPinCode().equals(request.getPinCode())) {
            throw new IllegalArgumentException("Invalid conference PIN code");
        }

        if (conference.getStatus() == ConferenceStatus.CREATED) {
            conference.setStatus(ConferenceStatus.ACTIVE);
            conference.setStartedAt(Instant.now());
            conference = conferenceRepository.save(conference);
        }

        boolean joined = imsCallClient.joinConference(voiceCall.getSessionId(), conference.getConferenceSipUri());
        if (!joined) {
            throw new RuntimeException("Failed to join conference via IMS Adapter");
        }

        ConferenceParticipant participant = ConferenceParticipant.builder()
                .conferenceId(conferenceId)
                .callId(request.getCallId())
                .phoneNumber(voiceCall.getFromNumber())
                .displayName(voiceCall.getDisplayName())
                .muted(request.getMute() != null && request.getMute())
                .deaf(request.getDeaf() != null && request.getDeaf())
                .joinedAt(Instant.now())
                .isActive(true)
                .build();
        participant = participantRepository.save(participant);

        voiceCall.setStatus(VoiceCallStatus.CONFERENCE_JOINED);
        voiceCall.setConferenceId(conferenceId);
        callRepository.save(voiceCall);

        log.info("Call {} joined conference {}", request.getCallId(), conferenceId);

        eventPublisher.publishCallStateEvent(
                request.getCallId(), voiceCall.getTenantId(), voiceCall.getOrgId(),
                voiceCall.getProjectId(), voiceCall.getFromNumber(), voiceCall.getToNumber(),
                VoiceCallStatus.IN_PROGRESS.name(), VoiceCallStatus.CONFERENCE_JOINED.name(),
                Map.of("conferenceId", conferenceId, "participantId", participant.getParticipantId())
        );

        return buildConferenceResponse(conference);
    }

    @Transactional
    public ConferenceResponse leaveConference(String conferenceId, String callId) {
        Conference conference = conferenceRepository.findByConferenceId(conferenceId)
                .orElseThrow(() -> new ConferenceNotFoundException(conferenceId));

        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        ConferenceParticipant participant = participantRepository
                .findByConferenceIdAndCallId(conferenceId, callId)
                .orElseThrow(() -> new RuntimeException("Call " + callId + " is not in conference " + conferenceId));

        imsCallClient.leaveConference(voiceCall.getSessionId(), conferenceId);

        participant.setLeftAt(Instant.now());
        participant.setIsActive(false);
        participantRepository.save(participant);

        voiceCall.setStatus(VoiceCallStatus.IN_PROGRESS);
        voiceCall.setConferenceId(null);
        callRepository.save(voiceCall);

        long activeParticipants = participantRepository.countByConferenceIdAndIsActive(conferenceId, true);
        if (activeParticipants == 0) {
            conference.setStatus(ConferenceStatus.COMPLETED);
            conference.setEndedAt(Instant.now());
            if (conference.getStartedAt() != null) {
                conference.setDuration(Duration.between(conference.getStartedAt(), conference.getEndedAt()));
            }
            conferenceRepository.save(conference);
        }

        log.info("Call {} left conference {}", callId, conferenceId);
        return buildConferenceResponse(conference);
    }

    @Transactional
    public void muteParticipant(String conferenceId, String callId, boolean mute) {
        Conference conference = conferenceRepository.findByConferenceId(conferenceId)
                .orElseThrow(() -> new ConferenceNotFoundException(conferenceId));

        ConferenceParticipant participant = participantRepository
                .findByConferenceIdAndCallId(conferenceId, callId)
                .orElseThrow(() -> new RuntimeException("Call " + callId + " is not in conference " + conferenceId));

        VoiceCall voiceCall = callRepository.findByCallId(callId)
                .orElseThrow(() -> new VoiceCallNotFoundException(callId));

        imsCallClient.conferenceMuteParticipant(conferenceId, participant.getParticipantId(), mute);

        participant.setMuted(mute);
        participantRepository.save(participant);

        voiceCall.setStatus(mute ? VoiceCallStatus.MUTED : VoiceCallStatus.CONFERENCE_JOINED);
        callRepository.save(voiceCall);

        log.info("Participant {} {} in conference {}", callId, mute ? "muted" : "unmuted", conferenceId);
    }

    public ConferenceResponse getConference(String conferenceId) {
        Conference conference = conferenceRepository.findByConferenceId(conferenceId)
                .orElseThrow(() -> new ConferenceNotFoundException(conferenceId));
        return buildConferenceResponse(conference);
    }

    private ConferenceResponse buildConferenceResponse(Conference conference) {
        ConferenceResponse response = voiceMapper.toConferenceResponse(conference);

        List<ConferenceParticipant> participants = participantRepository
                .findByConferenceIdAndIsActive(conference.getConferenceId(), true);

        response.setParticipantCount(participants.size());
        response.setParticipants(participants.stream()
                .map(voiceMapper::toParticipantResponse)
                .collect(Collectors.toList()));

        return response;
    }
}
