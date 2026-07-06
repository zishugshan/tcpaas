package com.imscpaas.number.repository;

import com.imscpaas.number.model.NumberOrder;
import com.imscpaas.number.model.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NumberOrderRepository extends JpaRepository<NumberOrder, UUID> {

    Optional<NumberOrder> findByOrderReference(String orderReference);

    Page<NumberOrder> findByTenantId(String tenantId, Pageable pageable);

    Page<NumberOrder> findByTenantIdAndOrganizationId(String tenantId, String organizationId, Pageable pageable);

    long countByTenantIdAndStatus(String tenantId, OrderStatus status);
}
