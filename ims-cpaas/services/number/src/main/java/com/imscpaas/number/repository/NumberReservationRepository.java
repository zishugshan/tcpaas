package com.imscpaas.number.repository;

import com.imscpaas.number.model.NumberReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NumberReservationRepository extends JpaRepository<NumberReservation, UUID> {

    Optional<NumberReservation> findByPhoneNumberAndStatus(String phoneNumber, String status);

    Optional<NumberReservation> findByIdAndTenantId(UUID id, String tenantId);

    long deleteByPhoneNumberAndTenantId(String phoneNumber, String tenantId);

    @Modifying
    @Query("DELETE FROM NumberReservation n WHERE n.expiresAt < :now")
    int deleteExpiredReservations(@Param("now") Instant now);
}
