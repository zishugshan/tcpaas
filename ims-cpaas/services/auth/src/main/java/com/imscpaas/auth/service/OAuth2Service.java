package com.imscpaas.auth.service;

import com.imscpaas.auth.model.OAuth2Client;
import com.imscpaas.auth.repository.OAuth2ClientRepository;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Timed("auth.oauth2")
public class OAuth2Service {

    private final OAuth2ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    @Cacheable(value = "oauth2Clients", key = "#clientId")
    public Optional<OAuth2Client> findByClientId(String clientId) {
        return clientRepository.findByClientIdAndEnabledTrue(clientId);
    }

    public boolean validateClientSecret(String rawSecret, String hashedSecret) {
        if (rawSecret == null || hashedSecret == null) return false;
        return passwordEncoder.matches(rawSecret, hashedSecret);
    }

    @Transactional(readOnly = true)
    public List<OAuth2Client> getEnabledClients() {
        return clientRepository.findByEnabledTrue();
    }

    @Transactional
    public OAuth2Client registerClient(OAuth2Client client) {
        if (clientRepository.existsByClientId(client.getClientId())) {
            throw new IllegalArgumentException("Client ID already exists: " + client.getClientId());
        }

        if (client.getId() == null) {
            client.setId(UUID.randomUUID().toString());
        }

        if (client.getClientSecret() != null && !client.getClientSecret().isBlank()) {
            client.setClientSecret(passwordEncoder.encode(client.getClientSecret()));
        }

        client.setEnabled(true);
        OAuth2Client saved = clientRepository.save(client);
        log.info("New OAuth2 client registered: {} ({})", saved.getClientName(), saved.getClientId());
        return saved;
    }

    @Transactional
    public OAuth2Client updateClient(String id, OAuth2Client updated) {
        OAuth2Client existing = clientRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Client not found: " + id));

        if (updated.getClientName() != null) existing.setClientName(updated.getClientName());
        if (updated.getClientDescription() != null) existing.setClientDescription(updated.getClientDescription());
        if (updated.getClientLogoUri() != null) existing.setClientLogoUri(updated.getClientLogoUri());
        if (updated.getRedirectUris() != null) existing.setRedirectUris(updated.getRedirectUris());
        if (updated.getPostLogoutRedirectUris() != null) existing.setPostLogoutRedirectUris(updated.getPostLogoutRedirectUris());
        if (updated.getScopes() != null) existing.setScopes(updated.getScopes());
        if (updated.getAuthorizationGrantTypes() != null) existing.setAuthorizationGrantTypes(updated.getAuthorizationGrantTypes());
        if (updated.getClientAuthenticationMethods() != null) existing.setClientAuthenticationMethods(updated.getClientAuthenticationMethods());
        if (updated.getClientSettings() != null) existing.setClientSettings(updated.getClientSettings());
        if (updated.getTokenSettings() != null) existing.setTokenSettings(updated.getTokenSettings());

        return clientRepository.save(existing);
    }

    @Transactional
    public void rotateClientSecret(String id) {
        OAuth2Client client = clientRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Client not found: " + id));

        String newSecret = UUID.randomUUID().toString().replace("-", "") +
            UUID.randomUUID().toString().replace("-", "");
        client.setClientSecret(passwordEncoder.encode(newSecret));
        clientRepository.save(client);

        log.info("Client secret rotated for: {} ({})", client.getClientName(), client.getClientId());
    }

    @Transactional
    public void disableClient(String id) {
        clientRepository.disableClient(id);
        log.info("OAuth2 client disabled: {}", id);
    }

    @Transactional(readOnly = true)
    public List<OAuth2Client> searchClients(String search) {
        return clientRepository.searchByName(search);
    }
}
