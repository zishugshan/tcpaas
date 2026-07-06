package com.imscpaas.auth.security;

import com.imscpaas.auth.exception.AuthException;
import com.imscpaas.auth.util.KeyGeneratorUtil;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import io.micrometer.core.annotation.Timed;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.*;

@Slf4j
@Component
@Timed("auth.jwt")
public class JwtTokenProvider {

    private final KeyGeneratorUtil keyGeneratorUtil;

    @Value("${app.jwt.access-token-expiration:900}")
    private long accessTokenExpiration;

    @Value("${app.jwt.refresh-token-expiration:604800}")
    private long refreshTokenExpiration;

    @Value("${app.jwt.issuer:https://auth.imscpaas.com}")
    private String issuer;

    @Value("${app.jwt.audience:imscpaas-platform}")
    private String audience;

    private RSAPrivateKey privateKey;
    private RSAPublicKey publicKey;
    private String keyId;

    public JwtTokenProvider(KeyGeneratorUtil keyGeneratorUtil) {
        this.keyGeneratorUtil = keyGeneratorUtil;
    }

    @PostConstruct
    public void init() {
        this.privateKey = keyGeneratorUtil.getPrivateKey();
        this.publicKey = keyGeneratorUtil.getPublicKey();
        this.keyId = keyGeneratorUtil.getRsaKey().getKeyID();
        log.info("JwtTokenProvider initialized with key ID: {}", keyId);
    }

    public String createToken(String userId, String email, Set<String> roles,
                              Map<String, Object> additionalClaims) {
        try {
            Instant now = Instant.now();
            Date issueDate = Date.from(now);
            Date expiryDate = Date.from(now.plusSeconds(accessTokenExpiration));

            JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
                .subject(userId)
                .issuer(issuer)
                .audience(audience)
                .issueTime(issueDate)
                .expirationTime(expiryDate)
                .jwtID(UUID.randomUUID().toString())
                .claim("type", "access")
                .claim("email", email)
                .claim("roles", roles != null ? new ArrayList<>(roles) : List.of("ROLE_USER"));

            if (additionalClaims != null) {
                additionalClaims.forEach(claimsBuilder::claim);
            }

            SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .keyID(keyId)
                    .type(JOSEObjectType.JWT)
                    .build(),
                claimsBuilder.build()
            );

            signedJWT.sign(new RSASSASigner(privateKey));

            return signedJWT.serialize();
        } catch (JOSEException e) {
            log.error("Failed to create JWT token: {}", e.getMessage());
            throw new AuthException("Failed to create JWT token", e);
        }
    }

    public JWTClaimsSet validateTokenAndGetClaims(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new RSASSAVerifier(publicKey);

            if (!signedJWT.verify(verifier)) {
                log.warn("JWT signature verification failed");
                return null;
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

            if (claims.getExpirationTime() != null &&
                claims.getExpirationTime().before(new Date())) {
                log.warn("JWT token is expired");
                return null;
            }

            return claims;
        } catch (Exception e) {
            log.warn("JWT token validation failed: {}", e.getMessage());
            return null;
        }
    }

    public String getUserIdFromToken(String token) {
        JWTClaimsSet claims = validateTokenAndGetClaims(token);
        if (claims == null) {
            throw new AuthException("Invalid or expired token");
        }
        return claims.getSubject();
    }

    public String getEmailFromToken(String token) {
        JWTClaimsSet claims = validateTokenAndGetClaims(token);
        if (claims == null) return null;
        try {
            return claims.getStringClaim("email");
        } catch (Exception e) {
            return null;
        }
    }

    public Set<String> getRolesFromToken(String token) {
        JWTClaimsSet claims = validateTokenAndGetClaims(token);
        if (claims == null) return Collections.emptySet();
        try {
            @SuppressWarnings("unchecked")
            List<String> rolesList = (List<String>) claims.getClaim("roles");
            return rolesList != null ? new HashSet<>(rolesList) : Collections.emptySet();
        } catch (Exception e) {
            return Collections.emptySet();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getClaimsFromToken(String token) {
        JWTClaimsSet claims = validateTokenAndGetClaims(token);
        if (claims == null) return Collections.emptyMap();
        try {
            Map<String, Object> result = new HashMap<>(claims.getClaims());
            result.remove("exp");
            result.remove("iat");
            return result;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public boolean validateToken(String token) {
        return validateTokenAndGetClaims(token) != null;
    }

    public long getAccessTokenExpiration() {
        return accessTokenExpiration;
    }

    public long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }
}
