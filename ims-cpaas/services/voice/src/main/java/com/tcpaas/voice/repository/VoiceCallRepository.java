package com.tcpaas.voice.repository;

import com.tcpaas.voice.model.VoiceCall;
import com.tcpaas.voice.model.VoiceCallStatus;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VoiceCallRepository extends JpaRepository<VoiceCall, UUID>, JpaSpecificationExecutor<VoiceCall> {

    Optional<VoiceCall> findByCallId(String callId);

    Optional<VoiceCall> findBySessionId(String sessionId);

    List<VoiceCall> findByTenantIdAndStatus(String tenantId, VoiceCallStatus status);

    List<VoiceCall> findByTenantIdAndOrgIdAndProjectId(String tenantId, String orgId, String projectId);

    long countByTenantIdAndStatus(String tenantId, VoiceCallStatus status);

    long countBySipTrunkIdAndStatus(String sipTrunkId, VoiceCallStatus status);

    List<VoiceCall> findByStatusInAndCreatedAtBefore(List<VoiceCallStatus> statuses, Instant before);

    @Modifying
    @Query("UPDATE VoiceCall v SET v.status = :status, v.endedAt = :endedAt WHERE v.callId = :callId")
    int updateStatusAndEndedAt(String callId, VoiceCallStatus status, Instant endedAt);

    @Modifying
    @Query("UPDATE VoiceCall v SET v.status = :status WHERE v.callId = :callId")
    int updateStatus(String callId, VoiceCallStatus status);

    @Modifying
    @Query("UPDATE VoiceCall v SET v.duration = :duration, v.cost = :cost, v.billingDurationSeconds = :billingSeconds WHERE v.callId = :callId")
    int updateBilling(String callId, java.time.Duration duration, java.math.BigDecimal cost, Integer billingSeconds);

    static Specification<VoiceCall> byTenantId(String tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
    }

    static Specification<VoiceCall> byOrgId(String orgId) {
        return (root, query, cb) -> cb.equal(root.get("orgId"), orgId);
    }

    static Specification<VoiceCall> byProjectId(String projectId) {
        return (root, query, cb) -> cb.equal(root.get("projectId"), projectId);
    }

    static Specification<VoiceCall> byStatus(VoiceCallStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<VoiceCall> byDirection(com.tcpaas.voice.model.CallDirection direction) {
        return (root, query, cb) -> cb.equal(root.get("direction"), direction);
    }

    static Specification<VoiceCall> byDateRange(Instant from, Instant to) {
        return (root, query, cb) -> cb.between(root.get("createdAt"), from, to);
    }

    static Specification<VoiceCall> byFromNumber(String from) {
        return (root, query, cb) -> cb.equal(root.get("fromNumber"), from);
    }

    static Specification<VoiceCall> byToNumber(String to) {
        return (root, query, cb) -> cb.equal(root.get("toNumber"), to);
    }
}
