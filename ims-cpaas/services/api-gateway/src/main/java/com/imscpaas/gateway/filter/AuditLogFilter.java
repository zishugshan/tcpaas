package com.imscpaas.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Component
public class AuditLogFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuditLogFilter.class);

    private final ObjectMapper objectMapper;

    public AuditLogFilter() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (path.startsWith("/actuator") || path.startsWith("/v3/api-docs") || path.startsWith("/swagger-ui")) {
            return chain.filter(exchange);
        }

        String requestId = request.getHeaders().getFirst("X-Request-Id");
        String traceId = request.getHeaders().getFirst("X-Trace-Id");
        String tenantId = request.getHeaders().getFirst("X-Tenant-Id");
        String userId = request.getHeaders().getFirst("X-User-Id");
        String apiKey = maskApiKey(request.getHeaders().getFirst("X-API-Key"));
        String method = request.getMethod().name();
        String queryParams = request.getURI().getQuery();
        String userAgent = request.getHeaders().getFirst("User-Agent");
        String remoteAddr = request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress() : "unknown";

        Map<String, Object> auditEvent = new LinkedHashMap<>();
        auditEvent.put("eventType", "API_REQUEST");
        auditEvent.put("requestId", requestId);
        auditEvent.put("traceId", traceId);
        auditEvent.put("tenantId", tenantId);
        auditEvent.put("userId", userId);
        auditEvent.put("apiKeyHash", apiKey);
        auditEvent.put("method", method);
        auditEvent.put("path", path);
        auditEvent.put("queryParams", queryParams);
        auditEvent.put("userAgent", userAgent);
        auditEvent.put("remoteAddr", remoteAddr);
        auditEvent.put("timestamp", Instant.now().toString());

        if (shouldCaptureBody(request)) {
            return captureAndAudit(exchange, chain, auditEvent);
        }

        log.info("Audit event: {}", toJson(auditEvent));

        return chain.filter(exchange);
    }

    private Mono<Void> captureAndAudit(ServerWebExchange exchange, GatewayFilterChain chain,
                                       Map<String, Object> auditEvent) {
        ServerHttpRequest request = exchange.getRequest();
        Flux<DataBuffer> requestBody = request.getBody();
        StringBuilder bodyString = new StringBuilder();

        return DataBufferUtils.join(requestBody)
                .flatMap(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    DataBufferUtils.release(dataBuffer);
                    String body = new String(bytes, StandardCharsets.UTF_8);
                    auditEvent.put("requestBody", truncateBody(body));

                    log.info("Audit event (with body): {}", toJson(auditEvent));

                    ServerHttpRequest mutatedRequest = new ServerHttpRequestDecorator(request) {
                        @Override
                        public Flux<DataBuffer> getBody() {
                            return Flux.just(exchange.getResponse().bufferFactory().wrap(bytes));
                        }
                    };

                    ServerHttpResponse mutatedResponse = new ServerHttpResponseDecorator(exchange.getResponse()) {
                        @Override
                        public Mono<Void> writeWith(org.reactivestreams.Publisher<? extends DataBuffer> body) {
                            return DataBufferUtils.join(body).flatMap(responseBuffer -> {
                                byte[] responseBytes = new byte[responseBuffer.readableByteCount()];
                                responseBuffer.read(responseBytes);
                                DataBufferUtils.release(responseBuffer);
                                auditEvent.put("responseBody", truncateBody(
                                        new String(responseBytes, StandardCharsets.UTF_8)));
                                auditEvent.put("statusCode",
                                        getDelegate().getStatusCode().value());
                                log.info("Audit event (response): {}", toJson(auditEvent));
                                return super.writeWith(Mono.just(
                                        exchange.getResponse().bufferFactory().wrap(responseBytes)));
                            });
                        }
                    };

                    return chain.filter(
                            exchange.mutate().request(mutatedRequest).response(mutatedResponse).build());
                });
    }

    private boolean shouldCaptureBody(ServerHttpRequest request) {
        MediaType contentType = request.getHeaders().getContentType();
        if (contentType == null) return false;
        String path = request.getURI().getPath();
        if (path.contains("/auth/login") || path.contains("/auth/register")) return false;
        return contentType.includes(MediaType.APPLICATION_JSON)
                || contentType.includes(MediaType.APPLICATION_FORM_URLENCODED);
    }

    private String truncateBody(String body) {
        if (body == null) return null;
        return body.length() > 4096 ? body.substring(0, 4096) + "..." : body;
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 8) return apiKey;
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }

    private String toJson(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize audit event: {}", e.getMessage());
            return "{}";
        }
    }

    @Override
    public int getOrder() {
        return -50;
    }
}
