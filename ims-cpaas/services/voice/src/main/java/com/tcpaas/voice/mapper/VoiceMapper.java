package com.tcpaas.voice.mapper;

import com.tcpaas.voice.dto.*;
import com.tcpaas.voice.model.*;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface VoiceMapper {

    CallResponse toCallResponse(VoiceCall voiceCall);

    List<CallResponse> toCallResponseList(List<VoiceCall> voiceCalls);

    RecordingResponse toRecordingResponse(CallRecording recording);

    List<RecordingResponse> toRecordingResponseList(List<CallRecording> recordings);

    @Mapping(target = "participantCount", ignore = true)
    @Mapping(target = "participants", ignore = true)
    ConferenceResponse toConferenceResponse(Conference conference);

    @Mapping(target = "participantId", source = "participantId")
    @Mapping(target = "isActive", source = "isActive")
    ConferenceResponse.ParticipantResponse toParticipantResponse(ConferenceParticipant participant);

    List<ConferenceResponse.ParticipantResponse> toParticipantResponseList(List<ConferenceParticipant> participants);

    IvrFlowResponse toIvrFlowResponse(IvrFlow ivrFlow);

    List<IvrFlowResponse> toIvrFlowResponseList(List<IvrFlow> ivrFlows);

    SipTrunkResponse toSipTrunkResponse(SipTrunk sipTrunk);

    List<SipTrunkResponse> toSipTrunkResponseList(List<SipTrunk> sipTrunks);

    CallQueueResponse toCallQueueResponse(CallQueue callQueue);

    List<CallQueueResponse> toCallQueueResponseList(List<CallQueue> callQueues);

    RingGroupResponse toRingGroupResponse(RingGroup ringGroup);

    List<RingGroupResponse> toRingGroupResponseList(List<RingGroup> ringGroups);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "callId", ignore = true)
    @Mapping(target = "status", constant = "QUEUED")
    @Mapping(target = "sipHeaders", ignore = true)
    @Mapping(target = "customHeaders", ignore = true)
    @Mapping(target = "callMetadata", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "duration", ignore = true)
    @Mapping(target = "cost", ignore = true)
    @Mapping(target = "answeredAt", ignore = true)
    @Mapping(target = "endedAt", ignore = true)
    @Mapping(target = "recordingId", ignore = true)
    @Mapping(target = "sessionId", ignore = true)
    @Mapping(target = "callSipId", ignore = true)
    @Mapping(target = "conferenceId", ignore = true)
    @Mapping(target = "errorMessage", ignore = true)
    VoiceCall toVoiceCall(CreateCallRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "recordingId", ignore = true)
    @Mapping(target = "status", constant = "INITIATING")
    @Mapping(target = "startedAt", ignore = true)
    @Mapping(target = "stoppedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "mediaServerId", ignore = true)
    @Mapping(target = "fileUrl", ignore = true)
    @Mapping(target = "filePath", ignore = true)
    @Mapping(target = "fileName", ignore = true)
    @Mapping(target = "fileSizeBytes", ignore = true)
    @Mapping(target = "duration", ignore = true)
    @Mapping(target = "sipCallId", ignore = true)
    @Mapping(target = "errorMessage", ignore = true)
    CallRecording toCallRecording(StartRecordingRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conferenceId", ignore = true)
    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "startedAt", ignore = true)
    @Mapping(target = "endedAt", ignore = true)
    @Mapping(target = "duration", ignore = true)
    @Mapping(target = "errorMessage", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "mediaServerId", ignore = true)
    @Mapping(target = "conferenceSipUri", ignore = true)
    Conference toConference(CreateConferenceRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "flowId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "menuOptions", ignore = true)
    @Mapping(target = "flowDefinition", ignore = true)
    IvrFlow toIvrFlow(IvrFlowRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "trunkId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "codecs", ignore = true)
    @Mapping(target = "acl", ignore = true)
    @Mapping(target = "customSipHeaders", ignore = true)
    @Mapping(target = "dnisRouting", ignore = true)
    SipTrunk toSipTrunk(SipTrunkRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "queueId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "agentIds", ignore = true)
    @Mapping(target = "skills", ignore = true)
    CallQueue toCallQueue(CallQueueRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ringGroupId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "members", ignore = true)
    RingGroup toRingGroup(RingGroupRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateVoiceCall(@MappingTarget VoiceCall target, VoiceCall source);
}
