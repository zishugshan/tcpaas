package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.CallRecording;
import com.tcpaas.voice.model.RecordingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CallRecordingRepository extends JpaRepository<CallRecording, UUID> {

    Optional<CallRecording> findByRecordingId(String recordingId);

    List<CallRecording> findByCallId(String callId);

    List<CallRecording> findByTenantId(String tenantId);

    List<CallRecording> findByStatus(RecordingStatus status);

    long countByCallId(String callId);
}
