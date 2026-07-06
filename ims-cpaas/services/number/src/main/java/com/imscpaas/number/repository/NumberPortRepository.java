package com.imscpaas.number.repository;

import com.imscpaas.number.model.NumberPort;
import com.imscpaas.number.model.PortStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NumberPortRepository extends JpaRepository<NumberPort, UUID> {

    Optional<NumberPort> findByPhoneNumber(String phoneNumber);

    Page<NumberPort> findByTenantId(String tenantId, Pageable pageable);

    Page<NumberPort> findByTenantIdAndOrganizationId(String tenantId, String organizationId, Pageable pageable);

    List<NumberPort> findByTenantIdAndPortStatus(String tenantId, PortStatus portStatus);

    long countByTenantIdAndPortStatus(String tenantId, PortStatus portStatus);
}
