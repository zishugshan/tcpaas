package com.imscpaas.sms.repository;

import com.imscpaas.sms.model.SmsCampaign;
import com.imscpaas.sms.model.SmsCampaign.CampaignStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SmsCampaignRepository extends JpaRepository<SmsCampaign, UUID> {

    Page<SmsCampaign> findByTenantId(String tenantId, Pageable pageable);

    Page<SmsCampaign> findByOrganizationId(String organizationId, Pageable pageable);

    Page<SmsCampaign> findByTenantIdAndOrganizationId(String tenantId, String organizationId, Pageable pageable);

    Optional<SmsCampaign> findByIdAndTenantId(UUID id, String tenantId);

    List<SmsCampaign> findByTenantIdAndStatus(String tenantId, CampaignStatus status);

    @Query("SELECT c FROM SmsCampaign c WHERE c.status = 'SCHEDULED' AND c.scheduledStart <= :now")
    List<SmsCampaign> findCampaignsReadyToStart(@Param("now") Instant now);

    @Modifying
    @Query("UPDATE SmsCampaign c SET c.status = :status WHERE c.id = :id")
    int updateStatus(@Param("id") UUID id, @Param("status") CampaignStatus status);

    @Modifying
    @Query("UPDATE SmsCampaign c SET c.sentCount = c.sentCount + :sent, " +
           "c.deliveredCount = c.deliveredCount + :delivered, " +
           "c.failedCount = c.failedCount + :failed WHERE c.id = :id")
    int updateCounts(@Param("id") UUID id,
                     @Param("sent") int sent,
                     @Param("delivered") int delivered,
                     @Param("failed") int failed);
}
