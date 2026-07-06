package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.CallQueue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CallQueueRepository extends JpaRepository<CallQueue, UUID> {

    Optional<CallQueue> findByQueueId(String queueId);

    List<CallQueue> findByTenantId(String tenantId);

    List<CallQueue> findByTenantIdAndEnabled(String tenantId, Boolean enabled);
}
