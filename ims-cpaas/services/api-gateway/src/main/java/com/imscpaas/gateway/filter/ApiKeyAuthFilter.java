package com.imscpaas.gateway.filter;

import com.imscpaas.gateway.service.ApiKeyService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component("apiKeyAuthGatewayFilter")
public class ApiKeyAuthFilter implements GatewayFilter, Ordered {

    private final ApiKeyService apiKeyService;

    private static final String[] PUBLIC_PATHS = {
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/actuator/health",
            "/actuator/info"
    };

    public ApiKeyAuthFilter(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String apiKey = exchange.getRequest().getHeaders().getFirst("X-API-Key");
        if (apiKey == null || apiKey.isBlank()) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            exchange.getResponse().getHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
            byte[] body = """
                    {"error":"unauthorized","message":"Missing X-API-Key header","status":401}
                    """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return exchange.getResponse()
                    .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
        }

        return apiKeyService.validateApiKey(apiKey)
                .flatMap(apiKeyInfo -> {
                    if (apiKeyInfo == null || !apiKeyInfo.isValid()) {
                        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                        exchange.getResponse().getHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
                        byte[] body = """
                                {"error":"forbidden","message":"Invalid or expired API key","status":403}
                                """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                        return exchange.getResponse()
                                .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
                    }
                    var request = exchange.getRequest().mutate();
                    if (apiKeyInfo.getTenantId() != null) {
                        request.header("X-Tenant-Id", apiKeyInfo.getTenantId());
                    }
                    if (apiKeyInfo.getProjectId() != null) {
                        request.header("X-Project-Id", apiKeyInfo.getProjectId());
                    }
                    if (apiKeyInfo.getUserId() != null) {
                        request.header("X-User-Id", apiKeyInfo.getUserId());
                    }
                    request.header("X-API-Key-Validated", "true");
                    return chain.filter(exchange.mutate().request(request.build()).build());
                });
    }

    @Override
    public int getOrder() {
        return -100;
    }

    private boolean isPublicPath(String path) {
        for (String publicPath : PUBLIC_PATHS) {
            if (path.startsWith(publicPath)) {
                return true;
            }
        }
        return false;
    }
}
