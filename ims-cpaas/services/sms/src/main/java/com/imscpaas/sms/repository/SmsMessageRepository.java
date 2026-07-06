package com.imscpaas.sms.repository;

import com.imscpaas.sms.model.MessageStatus;
import com.imscpaas.sms.model.SmsMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SmsMessageRepository extends JpaRepository<SmsMessage, UUID>, JpaSpecificationExecutor<SmsMessage> {

    @EntityGraph(value = "SmsMessage.full")
    Optional<SmsMessage> findById(UUID id);

    Page<SmsMessage> findByTenantId(String tenantId, Pageable pageable);

    Page<SmsMessage> findByOrganizationId(String organizationId, Pageable pageable);

    Page<SmsMessage> findByTenantIdAndOrganizationId(String tenantId, String organizationId, Pageable pageable);

    Page<SmsMessage> findByTenantIdAndStatus(String tenantId, MessageStatus status, Pageable pageable);

    Page<SmsMessage> findByTenantIdAndDirection(String tenantId, String direction, Pageable pageable);

    List<SmsMessage> findByCorrelationId(String correlationId);

    Optional<SmsMessage> findByProviderMessageId(String providerMessageId);

    long countByTenantIdAndCreatedAtBetween(String tenantId, Instant start, Instant end);

    @Query("SELECT m FROM SmsMessage m WHERE m.tenantId = :tenantId AND m.createdAt BETWEEN :start AND :end")
    Page<SmsMessage> findByTenantIdAndDateRange(
            @Param("tenantId") String tenantId,
            @Param("start") Instant start,
            @Param("end") Instant end,
            Pageable pageable);

    @Query("SELECT m FROM SmsMessage m WHERE m.tenantId = :tenantId AND m.organizationId = :orgId " +
           "AND m.status = :status AND m.createdAt BETWEEN :start AND :end")
    Page<SmsMessage> findByTenantOrgStatusAndDateRange(
            @Param("tenantId") String tenantId,
            @Param("orgId") String orgId,
            @Param("status") MessageStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end,
            Pageable pageable);

    @Query("SELECT m FROM SmsMessage m WHERE m.status IN :statuses AND m.retryCount < m.maxRetries " +
           "AND m.updatedAt < :before")
    List<SmsMessage> findMessagesToRetry(
            @Param("statuses") List<MessageStatus> statuses,
            @Param("before") Instant before,
            Pageable pageable);

    @Query("SELECT COUNT(m) FROM SmsMessage m WHERE m.tenantId = :tenantId " +
           "AND m.direction = 'OUTBOUND' AND m.createdAt >= :since")
    long countOutboundSince(@Param("tenantId") String tenantId, @Param("since") Instant since);

    @Modifying
    @Query("UPDATE SmsMessage m SET m.status = :status, m.statusReason = :reason, " +
           "m.providerMessageId = :providerMsgId WHERE m.id = :id")
    int updateStatus(@Param("id") UUID id,
                     @Param("status") MessageStatus status,
                     @Param("reason") String reason,
                     @Param("providerMsgId") String providerMsgId);

    @Modifying
    @Query("UPDATE SmsMessage m SET m.status = :status, m.deliveredAt = :deliveredAt, " +
           "m.statusReason = :reason WHERE m.providerMessageId = :providerMsgId")
    int updateDeliveryStatus(@Param("providerMsgId") String providerMsgId,
                             @Param("status") MessageStatus status,
                             @Param("deliveredAt") Instant deliveredAt,
                             @Param("reason") String reason);

    List<SmsMessage> findByCampaignId(UUID campaignId);

    @Query("SELECT m FROM SmsMessage m WHERE m.scheduleAt IS NOT NULL AND m.scheduleAt <= :now " +
           "AND m.status = 'SCHEDULED'")
    List<SmsMessage> findMessagesReadyToSend(@Param("now") Instant now, Pageable pageable);
}
