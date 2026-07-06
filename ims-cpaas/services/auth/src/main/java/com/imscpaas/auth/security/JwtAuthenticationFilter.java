package com.imscpaas.auth.security;

import com.imscpaas.auth.model.User;
import com.imscpaas.auth.repository.UserRepository;
import com.imscpaas.auth.service.ApiKeyService;
import com.nimbusds.jwt.JWTClaimsSet;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final ApiKeyService apiKeyService;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String API_KEY_HEADER = "X-Api-Key";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final List<String> SKIP_PATHS = List.of(
        "/auth/login", "/auth/register",
        "/auth/forgot-password", "/auth/reset-password",
        "/auth/refresh", "/auth/validate",
        "/actuator/health", "/actuator/info",
        "/oauth2/", "/api-docs", "/swagger-ui", "/v3/api-docs",
        "/.well-known"
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String path = request.getRequestURI();

            if (isSkippablePath(path)) {
                filterChain.doFilter(request, response);
                return;
            }

            String jwt = extractJwtFromRequest(request);
            String apiKey = extractApiKeyFromRequest(request);

            if (jwt != null) {
                authenticateWithJwt(jwt, request);
            } else if (apiKey != null) {
                authenticateWithApiKey(apiKey, request);
            }

        } catch (Exception e) {
            log.error("Authentication filter error: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private void authenticateWithJwt(String jwt, HttpServletRequest request) {
        JWTClaimsSet claims = jwtTokenProvider.validateTokenAndGetClaims(jwt);
        if (claims == null) {
            log.debug("Invalid JWT token");
            return;
        }

        String userId = claims.getSubject();
        if (userId == null) {
            log.debug("JWT token missing subject");
            return;
        }

        Optional<User> userOpt = userRepository.findById(UUID.fromString(userId));
        if (userOpt.isEmpty()) {
            log.debug("User not found for JWT subject: {}", userId);
            return;
        }

        User user = userOpt.get();
        if (!user.getEnabled()) {
            log.debug("User account is disabled: {}", userId);
            return;
        }

        Set<GrantedAuthority> authorities = extractAuthorities(claims, user);
        String email = user.getEmail();

        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(email, null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        log.debug("Authenticated user: {} via JWT (authorities: {})", email, authorities);
    }

    private void authenticateWithApiKey(String apiKey, HttpServletRequest request) {
        var key = apiKeyService.validateApiKey(apiKey);
        if (key == null) {
            log.debug("Invalid API key");
            return;
        }

        Optional<User> userOpt = userRepository.findById(key.getUserId());
        if (userOpt.isEmpty() || !userOpt.get().getEnabled()) {
            log.debug("User not found or disabled for API key owner: {}", key.getUserId());
            return;
        }

        User user = userOpt.get();
        Set<GrantedAuthority> authorities = new HashSet<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_API_KEY"));

        if (key.getPermissions() != null) {
            key.getPermissions().forEach(perm ->
                authorities.add(new SimpleGrantedAuthority("PERMISSION_" + perm)));
        }

        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        log.debug("Authenticated user: {} via API key (authorities: {})", user.getEmail(), authorities);
    }

    @SuppressWarnings("unchecked")
    private Set<GrantedAuthority> extractAuthorities(JWTClaimsSet claims, User user) {
        Set<GrantedAuthority> authorities = new HashSet<>();

        if (user.getRoles() != null) {
            user.getRoles().forEach(role -> {
                String roleName = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                authorities.add(new SimpleGrantedAuthority(roleName));
            });
        }

        try {
            Object rolesObj = claims.getClaim("roles");
            if (rolesObj instanceof List) {
                ((List<String>) rolesObj).forEach(role -> {
                    String roleName = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                    authorities.add(new SimpleGrantedAuthority(roleName));
                });
            }
        } catch (Exception ignored) {}

        if (authorities.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        }

        return authorities;
    }

    private String extractJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    private String extractApiKeyFromRequest(HttpServletRequest request) {
        return request.getHeader(API_KEY_HEADER);
    }

    private boolean isSkippablePath(String path) {
        for (String skipPath : SKIP_PATHS) {
            if (pathMatcher.match(skipPath, path) || path.startsWith(skipPath)) {
                return true;
            }
        }
        return false;
    }
}
