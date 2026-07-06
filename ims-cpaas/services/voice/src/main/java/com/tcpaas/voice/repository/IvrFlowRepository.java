package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.IvrFlow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IvrFlowRepository extends JpaRepository<IvrFlow, UUID> {

    Optional<IvrFlow> findByFlowId(String flowId);

    List<IvrFlow> findByTenantId(String tenantId);

    List<IvrFlow> findByTenantIdAndEnabled(String tenantId, Boolean enabled);

    Optional<IvrFlow> findByTenantIdAndDefaultFlow(String tenantId, Boolean defaultFlow);

    boolean existsByTenantIdAndName(String tenantId, String name);
}
