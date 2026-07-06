package com.imscpaas.auth.config;

import com.imscpaas.auth.repository.OAuth2ClientRepository;
import com.imscpaas.auth.util.KeyGeneratorUtil;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.web.SecurityFilterChain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class AuthorizationServerConfig {

    private final KeyGeneratorUtil keyGeneratorUtil;
    private final PasswordEncoder passwordEncoder;
    private final OAuth2ClientRepository oAuth2ClientRepository;

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfigurer authorizationServerConfigurer =
            new OAuth2AuthorizationServerConfigurer();

        http
            .securityMatcher(authorizationServerConfigurer.getEndpointsMatcher())
            .with(authorizationServerConfigurer, Customizer.withDefaults())
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/oauth2/**", "/.well-known/**").permitAll()
                .anyRequest().authenticated()
            )
            .csrf(AbstractHttpConfigurer::disable);

        return http.build();
    }

    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate) {
        JdbcRegisteredClientRepository repository = new JdbcRegisteredClientRepository(jdbcTemplate);
        loadClientsFromDatabase(repository);
        return repository;
    }

    private void loadClientsFromDatabase(JdbcRegisteredClientRepository repository) {
        try {
            var clients = oAuth2ClientRepository.findByEnabledTrue();
            for (var client : clients) {
                RegisteredClient.Builder builder = RegisteredClient.withId(client.getId())
                    .clientId(client.getClientId())
                    .clientName(client.getClientName());

                if (client.getClientSecret() != null && !client.getClientSecret().isBlank()) {
                    builder.clientSecret(client.getClientSecret());
                }

                for (String uri : client.getRedirectUriArray()) {
                    if (!uri.isBlank()) builder.redirectUri(uri.trim());
                }

                for (String scope : client.getScopeArray()) {
                    if (!scope.isBlank()) builder.scope(scope.trim());
                }

                for (String grantType : client.getGrantTypeArray()) {
                    if (!grantType.isBlank()) {
                        builder.authorizationGrantType(new AuthorizationGrantType(grantType.trim()));
                    }
                }

                for (String method : client.getAuthMethodArray()) {
                    if (!method.isBlank()) {
                        builder.clientAuthenticationMethod(new ClientAuthenticationMethod(method.trim()));
                    }
                }

                builder.clientSettings(ClientSettings.builder()
                    .requireProofKey(true)
                    .requireAuthorizationConsent(true)
                    .build());

                builder.tokenSettings(TokenSettings.builder()
                    .accessTokenFormat(OAuth2TokenFormat.SELF_CONTAINED)
                    .accessTokenTimeToLive(Duration.ofSeconds(900))
                    .refreshTokenTimeToLive(Duration.ofSeconds(604800))
                    .reuseRefreshTokens(true)
                    .build());

                repository.save(builder.build());
                log.info("Registered OAuth2 client: {} ({})", client.getClientName(), client.getClientId());
            }
        } catch (Exception e) {
            log.warn("Could not load OAuth2 clients from database: {}", e.getMessage());
        }
    }

    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        RSAKey rsaKey = keyGeneratorUtil.getRsaKey();
        JWKSet jwkSet = new JWKSet(rsaKey);
        return new ImmutableJWKSet<>(jwkSet);
    }

    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder()
            .issuer("https://auth.imscpaas.com")
            .authorizationEndpoint("/oauth2/authorize")
            .tokenEndpoint("/oauth2/token")
            .tokenIntrospectionEndpoint("/oauth2/introspect")
            .tokenRevocationEndpoint("/oauth2/revoke")
            .jwkSetEndpoint("/oauth2/jwks")
            .oidcUserInfoEndpoint("/oauth2/userinfo")
            .oidcClientRegistrationEndpoint("/oauth2/register")
            .build();
    }

    @Bean
    public OAuth2TokenCustomizer<JwtEncodingContext> jwtTokenCustomizer() {
        return context -> {
            if (context.getPrincipal() != null &&
                context.getPrincipal() instanceof OAuth2AuthenticatedPrincipal principal) {
                context.getClaims().claim("auth_time", Instant.now().getEpochSecond());
                if (principal.getAttributes().containsKey("tenant_id")) {
                    context.getClaims().claim("tenant_id",
                        principal.getAttributes().get("tenant_id"));
                }
                if (principal.getAttributes().containsKey("organization_id")) {
                    context.getClaims().claim("organization_id",
                        principal.getAttributes().get("organization_id"));
                }
            }
        };
    }

    @Bean
    public OAuth2AuthorizationService authorizationService(JdbcTemplate jdbcTemplate,
                                                           RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClientRepository);
    }

    @Bean
    public OAuth2AuthorizationConsentService authorizationConsentService(JdbcTemplate jdbcTemplate,
                                                                         RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationConsentService(jdbcTemplate, registeredClientRepository);
    }
}
