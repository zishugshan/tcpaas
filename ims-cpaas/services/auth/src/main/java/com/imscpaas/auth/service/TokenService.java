package com.imscpaas.auth.service;

import com.imscpaas.auth.model.RefreshToken;
import com.imscpaas.auth.model.User;
import com.imscpaas.auth.repository.UserRepository;
import com.imscpaas.auth.util.KeyGeneratorUtil;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Timed("auth.token")
public class TokenService {

    private final KeyGeneratorUtil keyGeneratorUtil;
    private final RedisTemplate<String, Object> redisTemplate;
    private final UserRepository userRepository;

    @Value("${app.jwt.access-token-expiration:900}")
    private long accessTokenExpiration;

    @Value("${app.jwt.refresh-token-expiration:604800}")
    private long refreshTokenExpiration;

    @Value("${app.jwt.issuer:https://auth.imscpaas.com}")
    private String issuer;

    @Value("${app.jwt.audience:imscpaas-platform}")
    private String audience;

    private static final String REFRESH_TOKEN_KEY_PREFIX = "refresh_token:";
    private static final String BLACKLIST_KEY_PREFIX = "token_blacklist:";

    public String generateAccessToken(User user, Map<String, Object> additionalClaims) {
        try {
            Instant now = Instant.now();
            Instant expiry = now.plusSeconds(accessTokenExpiration);

            JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
                .subject(user.getId().toString())
                .issuer(issuer)
                .audience(audience)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(expiry))
                .jwtID(UUID.randomUUID().toString())
                .claim("email", user.getEmail())
                .claim("roles", user.getRoles() != null ?
                    new ArrayList<>(user.getRoles()) : List.of("ROLE_USER"))
                .claim("name", user.getFullName())
                .claim("verified", user.getEmailVerified());

            if (user.getTenantId() != null) {
                claimsBuilder.claim("tenant_id", user.getTenantId());
            }
            if (user.getOrganizationId() != null) {
                claimsBuilder.claim("organization_id", user.getOrganizationId());
            }
            if (additionalClaims != null) {
                additionalClaims.forEach(claimsBuilder::claim);
            }

            JWTClaimsSet claims = claimsBuilder.build();

            SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .keyID(keyGeneratorUtil.getRsaKey().getKeyID())
                    .type(JOSEObjectType.JWT)
                    .build(),
                claims
            );

            JWSSigner signer = new RSASSASigner(keyGeneratorUtil.getPrivateKey());
            signedJWT.sign(signer);

            log.debug("Generated access token for user: {} (expires: {})", user.getEmail(), expiry);
            return signedJWT.serialize();
        } catch (JOSEException e) {
            log.error("Failed to generate access token for user {}: {}", user.getEmail(), e.getMessage());
            throw new RuntimeException("Failed to generate access token", e);
        }
    }

    public String generateRefreshToken(User user, String clientId) {
        try {
            Instant now = Instant.now();
            Instant expiry = now.plusSeconds(refreshTokenExpiration);
            String tokenJti = UUID.randomUUID().toString();

            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(user.getId().toString())
                .issuer(issuer)
                .audience(audience)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(expiry))
                .jwtID(tokenJti)
                .claim("type", "refresh")
                .claim("email", user.getEmail())
                .build();

            SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .keyID(keyGeneratorUtil.getRsaKey().getKeyID())
                    .type(JOSEObjectType.JWT)
                    .build(),
                claims
            );

            JWSSigner signer = new RSASSASigner(keyGeneratorUtil.getPrivateKey());
            signedJWT.sign(signer);
            String tokenValue = signedJWT.serialize();

            RefreshToken refreshToken = RefreshToken.builder()
                .id(tokenJti)
                .tokenJti(tokenJti)
                .userId(user.getId())
                .clientId(clientId)
                .tokenValue(tokenValue)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiry)
                .revoked(false)
                .tenantId(user.getTenantId())
                .organizationId(user.getOrganizationId())
                .build();

            redisTemplate.opsForValue().set(
                REFRESH_TOKEN_KEY_PREFIX + tokenJti,
                refreshToken,
                refreshTokenExpiration,
                TimeUnit.SECONDS
            );

            log.debug("Generated refresh token for user: {} (expires: {})", user.getEmail(), expiry);
            return tokenValue;
        } catch (JOSEException e) {
            log.error("Failed to generate refresh token for user {}: {}", user.getEmail(), e.getMessage());
            throw new RuntimeException("Failed to generate refresh token", e);
        }
    }

    public JWTClaimsSet validateToken(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new RSASSAVerifier(keyGeneratorUtil.getPublicKey());

            if (!signedJWT.verify(verifier)) {
                log.warn("Token signature verification failed");
                return null;
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date expiration = claims.getExpirationTime();
            if (expiration != null && expiration.before(new Date())) {
                log.warn("Token is expired (expired at: {})", expiration);
                return null;
            }

            String jti = claims.getJWTID();
            if (jti != null && isTokenBlacklisted(jti)) {
                log.warn("Token has been revoked: {}", jti);
                return null;
            }

            return claims;
        } catch (java.text.ParseException | JOSEException e) {
            log.warn("Token validation failed: {}", e.getMessage());
            return null;
        }
    }

    public JWTClaimsSet validateRefreshToken(String refreshTokenValue) {
        try {
            JWTClaimsSet claims = validateToken(refreshTokenValue);
            if (claims == null) return null;

            String tokenType = claims.getStringClaim("type");
            if (!"refresh".equals(tokenType)) {
                log.warn("Token is not a refresh token");
                return null;
            }

            String jti = claims.getJWTID();
            RefreshToken storedToken = (RefreshToken) redisTemplate.opsForValue()
                .get(REFRESH_TOKEN_KEY_PREFIX + jti);

            if (storedToken == null || storedToken.isRevoked() || storedToken.isExpired()) {
                log.warn("Stored refresh token is invalid or expired");
                return null;
            }

            return claims;
        } catch (Exception e) {
            log.warn("Refresh token validation failed: {}", e.getMessage());
            return null;
        }
    }

    public TokenPair refreshAccessToken(String refreshTokenValue) {
        JWTClaimsSet claims = validateRefreshToken(refreshTokenValue);
        if (claims == null) {
            throw new SecurityException("Invalid or expired refresh token");
        }

        try {
            UUID userId = UUID.fromString(claims.getSubject());
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

            revokeRefreshToken(claims.getJWTID());

            String newAccessToken = generateAccessToken(user, null);
            String newRefreshToken = generateRefreshToken(user, claims.getStringClaim("clientId"));

            log.info("Refreshed tokens for user: {}", user.getEmail());
            return new TokenPair(newAccessToken, newRefreshToken, accessTokenExpiration);
        } catch (Exception e) {
            log.error("Failed to refresh token: {}", e.getMessage());
            throw new RuntimeException("Failed to refresh token", e);
        }
    }

    public void revokeToken(String token) {
        try {
            JWTClaimsSet claims = validateToken(token);
            if (claims != null) {
                String jti = claims.getJWTID();
                if (jti != null) {
                    blacklistToken(jti, claims.getExpirationTime());
                }
            }
        } catch (Exception e) {
            log.warn("Error revoking token: {}", e.getMessage());
        }
    }

    public void revokeRefreshToken(String tokenJti) {
        try {
            String key = REFRESH_TOKEN_KEY_PREFIX + tokenJti;
            RefreshToken storedToken = (RefreshToken) redisTemplate.opsForValue().get(key);
            if (storedToken != null) {
                storedToken.setRevoked(true);
                redisTemplate.opsForValue().set(key, storedToken, refreshTokenExpiration, TimeUnit.SECONDS);
                log.debug("Revoked refresh token: {}", tokenJti);
            }
        } catch (Exception e) {
            log.warn("Error revoking refresh token {}: {}", tokenJti, e.getMessage());
        }
    }

    public void revokeAllUserTokens(UUID userId) {
        try {
            Set<String> keys = redisTemplate.keys(REFRESH_TOKEN_KEY_PREFIX + "*");
            if (keys != null) {
                for (String key : keys) {
                    RefreshToken token = (RefreshToken) redisTemplate.opsForValue().get(key);
                    if (token != null && userId.equals(token.getUserId())) {
                        token.setRevoked(true);
                        redisTemplate.opsForValue().set(key, token, refreshTokenExpiration, TimeUnit.SECONDS);
                    }
                }
            }
            log.info("Revoked all tokens for user: {}", userId);
        } catch (Exception e) {
            log.warn("Error revoking all tokens for user {}: {}", userId, e.getMessage());
        }
    }

    private void blacklistToken(String jti, Date expiration) {
        try {
            long ttl = expiration != null ?
                Math.max(0, (expiration.getTime() - System.currentTimeMillis()) / 1000) : 900;
            redisTemplate.opsForValue().set(
                BLACKLIST_KEY_PREFIX + jti,
                "revoked",
                ttl,
                TimeUnit.SECONDS
            );
        } catch (Exception e) {
            log.warn("Error blacklisting token {}: {}", jti, e.getMessage());
        }
    }

    private boolean isTokenBlacklisted(String jti) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_KEY_PREFIX + jti));
        } catch (Exception e) {
            log.warn("Error checking token blacklist: {}", e.getMessage());
            return false;
        }
    }

    public long getAccessTokenExpiration() {
        return accessTokenExpiration;
    }

    public long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }

    public record TokenPair(String accessToken, String refreshToken, long expiresIn) {}
}
