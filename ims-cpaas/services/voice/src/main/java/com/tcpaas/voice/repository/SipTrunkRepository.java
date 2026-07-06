package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.SipTrunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SipTrunkRepository extends JpaRepository<SipTrunk, UUID> {

    Optional<SipTrunk> findByTrunkId(String trunkId);

    List<SipTrunk> findByTenantId(String tenantId);

    List<SipTrunk> findByTenantIdAndEnabled(String tenantId, Boolean enabled);

    Optional<SipTrunk> findByTenantIdAndName(String tenantId, String name);
}
