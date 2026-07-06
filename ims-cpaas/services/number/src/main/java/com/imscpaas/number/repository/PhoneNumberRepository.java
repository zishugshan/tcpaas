package com.imscpaas.number.repository;

import com.imscpaas.number.model.NumberStatus;
import com.imscpaas.number.model.PhoneNumber;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhoneNumberRepository extends JpaRepository<PhoneNumber, UUID>, JpaSpecificationExecutor<PhoneNumber> {

    Optional<PhoneNumber> findByPhoneNumber(String phoneNumber);

    Optional<PhoneNumber> findByIdAndTenantId(UUID id, String tenantId);

    Optional<PhoneNumber> findByPhoneNumberAndTenantId(String phoneNumber, String tenantId);

    List<PhoneNumber> findByTenantIdAndStatus(String tenantId, NumberStatus status);

    Page<PhoneNumber> findByTenantId(String tenantId, Pageable pageable);

    Page<PhoneNumber> findByTenantIdAndOrganizationId(String tenantId, String organizationId, Pageable pageable);

    long countByTenantIdAndStatus(String tenantId, NumberStatus status);

    boolean existsByPhoneNumber(String phoneNumber);

    Optional<PhoneNumber> findByPhoneNumberAndStatus(String phoneNumber, NumberStatus status);

    @Modifying
    @Query("UPDATE PhoneNumber p SET p.status = :status WHERE p.id = :id")
    int updateStatus(@Param("id") UUID id, @Param("status") NumberStatus status);

    @Modifying
    @Query("UPDATE PhoneNumber p SET p.status = :status WHERE p.phoneNumber IN :numbers")
    int bulkUpdateStatus(@Param("numbers") List<String> numbers, @Param("status") NumberStatus status);

    List<PhoneNumber> findByCountryCodeAndStatus(String countryCode, NumberStatus status);

    List<PhoneNumber> findByStatusAndExpirationDateBefore(NumberStatus status, java.time.Instant date);
}
