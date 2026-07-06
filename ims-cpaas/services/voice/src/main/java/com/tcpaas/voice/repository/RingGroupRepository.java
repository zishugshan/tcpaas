package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.RingGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RingGroupRepository extends JpaRepository<RingGroup, UUID> {

    Optional<RingGroup> findByRingGroupId(String ringGroupId);

    List<RingGroup> findByTenantId(String tenantId);

    List<RingGroup> findByTenantIdAndEnabled(String tenantId, Boolean enabled);
}
