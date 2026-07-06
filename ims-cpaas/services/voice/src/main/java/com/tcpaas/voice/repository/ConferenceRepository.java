package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.Conference;
import com.tcpaas.voice.model.ConferenceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConferenceRepository extends JpaRepository<Conference, UUID> {

    Optional<Conference> findByConferenceId(String conferenceId);

    List<Conference> findByTenantId(String tenantId);

    List<Conference> findByStatus(ConferenceStatus status);

    long countByTenantIdAndStatus(String tenantId, ConferenceStatus status);
}
