package com.imscpaas.auth.repository;

import com.imscpaas.auth.model.OAuth2Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OAuth2ClientRepository extends JpaRepository<OAuth2Client, String> {

    Optional<OAuth2Client> findByClientId(String clientId);

    Optional<OAuth2Client> findByClientIdAndEnabledTrue(String clientId);

    List<OAuth2Client> findByEnabledTrue();

    List<OAuth2Client> findByCreatedBy(UUID createdBy);

    boolean existsByClientId(String clientId);

    @Query("SELECT c FROM OAuth2Client c WHERE c.enabled = true AND c.clientName LIKE %:search%")
    List<OAuth2Client> searchByName(@Param("search") String search);

    @Modifying
    @Transactional
    @Query("UPDATE OAuth2Client c SET c.enabled = false WHERE c.id = :id")
    void disableClient(@Param("id") String id);

    @Modifying
    @Transactional
    @Query("UPDATE OAuth2Client c SET c.clientSecret = :secret WHERE c.id = :id")
    void updateClientSecret(@Param("id") String id, @Param("secret") String secret);
}
