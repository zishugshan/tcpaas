package com.imscpaas.sms.repository;

import com.imscpaas.sms.model.SmsTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SmsTemplateRepository extends JpaRepository<SmsTemplate, UUID> {

    Page<SmsTemplate> findByTenantId(String tenantId, Pageable pageable);

    Page<SmsTemplate> findByOrganizationId(String organizationId, Pageable pageable);

    Page<SmsTemplate> findByTenantIdAndOrganizationId(String tenantId, String organizationId, Pageable pageable);

    List<SmsTemplate> findByTenantIdAndIsActiveTrue(String tenantId);

    Optional<SmsTemplate> findByIdAndTenantId(UUID id, String tenantId);

    List<SmsTemplate> findByTenantIdAndCategory(String tenantId, String category);

    boolean existsByTenantIdAndName(String tenantId, String name);
}
