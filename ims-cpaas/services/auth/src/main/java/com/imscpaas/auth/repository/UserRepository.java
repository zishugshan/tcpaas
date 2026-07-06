package com.imscpaas.auth.repository;

import com.imscpaas.auth.model.User;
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
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailAndEnabledTrue(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndEnabledTrue(String email);

    @Query("SELECT u FROM User u WHERE u.tenantId = :tenantId AND u.enabled = true")
    List<User> findAllByTenantId(@Param("tenantId") String tenantId);

    @Query("SELECT u FROM User u WHERE u.organizationId = :orgId AND u.enabled = true")
    List<User> findAllByOrganizationId(@Param("orgId") String organizationId);

    @Query("SELECT u FROM User u WHERE u.email LIKE %:domain%")
    List<User> findByEmailDomain(@Param("domain") String domain);

    @Query("SELECT COUNT(u) FROM User u WHERE u.tenantId = :tenantId")
    long countByTenantId(@Param("tenantId") String tenantId);

    @Query("SELECT u FROM User u WHERE u.failedLoginAttempts >= :maxAttempts AND u.lockoutTime IS NOT NULL AND u.lockoutTime < :now")
    List<User> findLockedAccountsToUnlock(@Param("maxAttempts") int maxAttempts, @Param("now") Instant now);

    @Query("SELECT u FROM User u WHERE u.emailVerified = false AND u.createdAt < :threshold")
    List<User> findUnverifiedUsersOlderThan(@Param("threshold") Instant threshold);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.lastLoginAt = :now, u.lastLoginIp = :ip, u.failedLoginAttempts = 0, u.lockoutTime = null WHERE u.id = :userId")
    void updateLoginSuccess(@Param("userId") UUID userId, @Param("now") Instant now, @Param("ip") String ip);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.failedLoginAttempts = u.failedLoginAttempts + 1 WHERE u.email = :email")
    void incrementFailedAttempts(@Param("email") String email);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.lockoutTime = :lockoutTime WHERE u.email = :email")
    void lockAccount(@Param("email") String email, @Param("lockoutTime") Instant lockoutTime);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.password = :password WHERE u.id = :userId")
    void updatePassword(@Param("userId") UUID userId, @Param("password") String password);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.emailVerified = true WHERE u.id = :userId")
    void verifyEmail(@Param("userId") UUID userId);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.enabled = :enabled WHERE u.id = :userId")
    void setEnabled(@Param("userId") UUID userId, @Param("enabled") boolean enabled);
}
