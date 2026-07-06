package com.imscpaas.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh",
            "/api/v1/auth/me",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/actuator/health",
            "/actuator/info",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/webjars/**",
            "/api/v1/numbers/**",
            "/api/v1/sms/**",
            "/api/v1/voice/**"
    };

    private static final Map<String, List<String>> RBAC_RULES = Map.of(
            "ADMIN", List.of("/api/v1/admin/**", "/actuator/**"),
            "MANAGER", List.of("/api/v1/tenant/**", "/api/v1/billing/**", "/api/v1/usage/**"),
            "DEVELOPER", List.of("/api/v1/developer/**", "/api/v1/email/**"),
            "USER", List.of("/api/v1/identity/**", "/api/v1/notifications/**", "/api/v1/webhooks/**")
    );

    private static final Map<String, List<String>> SHARED_RBAC_RULES = Map.of(
            "/api/v1/sms/**", List.of("USER", "DEVELOPER", "ADMIN"),
            "/api/v1/voice/**", List.of("USER", "DEVELOPER", "ADMIN"),
            "/api/v1/numbers/**", List.of("USER", "DEVELOPER", "ADMIN")
    );

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(ServerHttpSecurity.CorsSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchanges -> {
                    exchanges.pathMatchers(PUBLIC_PATHS).permitAll();
                    exchanges.pathMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    RBAC_RULES.forEach((role, paths) -> {
                        for (String path : paths) {
                            exchanges.pathMatchers(path).hasRole(role);
                        }
                    });
                    SHARED_RBAC_RULES.forEach((path, roles) -> {
                        exchanges.pathMatchers(path).hasAnyRole(roles.toArray(new String[0]));
                    });
                    exchanges.anyExchange().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(reactiveJwtAuthenticationConverter())
                        )
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler(accessDeniedHandler())
                )
                .build();
    }

    @Bean
    public ServerAccessDeniedHandler accessDeniedHandler() {
        return (exchange, denied) -> {
            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.FORBIDDEN);
            exchange.getResponse().getHeaders().setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
            byte[] body = """
                    {"error":"forbidden","message":"Insufficient permissions","status":403}
                    """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return exchange.getResponse()
                    .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
        };
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> reactiveJwtAuthenticationConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter());
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    private Converter<Jwt, Collection<GrantedAuthority>> jwtGrantedAuthoritiesConverter() {
        return jwt -> {
            var roles = jwt.getClaimAsStringList("roles");
            if (roles == null || roles.isEmpty()) {
                return List.of();
            }
            return roles.stream()
                    .map(role -> {
                        String r = role.toUpperCase();
                        if (!r.startsWith("ROLE_")) {
                            r = "ROLE_" + r;
                        }
                        return new SimpleGrantedAuthority(r);
                    })
                    .collect(Collectors.toList());
        };
    }
}
