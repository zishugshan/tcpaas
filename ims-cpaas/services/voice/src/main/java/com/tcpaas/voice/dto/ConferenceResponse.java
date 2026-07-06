package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConferenceResponse {
    private String conferenceId;
    private String name;
    private String status;
    private Boolean muted;
    private Boolean recordConference;
    private Integer maxParticipants;
    private Integer participantCount;
    private List<ParticipantResponse> participants;
    private Duration duration;
    private Instant createdAt;
    private Instant startedAt;
    private Instant endedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParticipantResponse {
        private String participantId;
        private String callId;
        private String phoneNumber;
        private String displayName;
        private Boolean muted;
        private Boolean deaf;
        private Boolean isSpeaker;
        private Instant joinedAt;
        private Boolean isActive;
    }
}
