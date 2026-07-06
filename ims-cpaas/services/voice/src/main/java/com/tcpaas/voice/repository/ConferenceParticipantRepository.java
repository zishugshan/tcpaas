package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.ConferenceParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConferenceParticipantRepository extends JpaRepository<ConferenceParticipant, UUID> {

    List<ConferenceParticipant> findByConferenceId(String conferenceId);

    Optional<ConferenceParticipant> findByConferenceIdAndParticipantId(String conferenceId, String participantId);

    Optional<ConferenceParticipant> findByConferenceIdAndCallId(String conferenceId, String callId);

    List<ConferenceParticipant> findByConferenceIdAndIsActive(String conferenceId, Boolean isActive);

    long countByConferenceIdAndIsActive(String conferenceId, Boolean isActive);

    void deleteByConferenceId(String conferenceId);
}
