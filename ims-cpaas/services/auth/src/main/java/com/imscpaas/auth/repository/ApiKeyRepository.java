package com.imscpaas.auth.repository;

import com.imscpaas.auth.model.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {

    Optional<ApiKey> findByKeyHash(String keyHash);

    Optional<ApiKey> findByKeyHashAndEnabledTrue(String keyHash);

    List<ApiKey> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<ApiKey> findByUserIdAndEnabledTrueOrderByCreatedAtDesc(UUID userId);

    @Query("SELECT a FROM ApiKey a WHERE a.userId = :userId AND a.enabled = true AND (a.expiresAt IS NULL OR a.expiresAt > :now)")
    List<ApiKey> findActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);

    @Query("SELECT a FROM ApiKey a WHERE a.enabled = true AND (a.expiresAt IS NOT NULL AND a.expiresAt < :now)")
    List<ApiKey> findExpiredKeys(@Param("now") Instant now);

    boolean existsByUserIdAndName(UUID userId, String name);

    long countByUserId(UUID userId);

    @Modifying
    @Transactional
    @Query("UPDATE ApiKey a SET a.lastUsedAt = :now WHERE a.id = :id")
    void updateLastUsed(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying
    @Transactional
    @Query("UPDATE ApiKey a SET a.enabled = false WHERE a.id = :id")
    void disableKey(@Param("id") UUID id);

    @Modifying
    @Transactional
    @Query("DELETE FROM ApiKey a WHERE a.id = :id AND a.userId = :userId")
    int deleteByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);

    @Modifying
    @Transactional
    @Query("DELETE FROM ApiKey a WHERE a.expiresAt IS NOT NULL AND a.expiresAt < :now")
    int deleteExpiredKeys(@Param("now") Instant now);
}
