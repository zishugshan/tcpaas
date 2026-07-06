package com.imscpaas.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final Logger auditLog = LoggerFactory.getLogger("AUDIT_LOGGER");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();
        ServerHttpRequest request = exchange.getRequest();
        String reqId = request.getHeaders().getFirst("X-Request-Id");
        if (reqId == null) {
            reqId = UUID.randomUUID().toString();
        }
        String trId = request.getHeaders().getFirst("X-Trace-Id");
        if (trId == null) {
            trId = UUID.randomUUID().toString();
        }

        final String requestId = reqId;
        final String traceId = trId;

        try {
            MDC.put("requestId", requestId);
            MDC.put("traceId", traceId);
            MDC.put("method", request.getMethod().name());
            MDC.put("path", request.getURI().getPath());
            MDC.put("remoteAddr", request.getRemoteAddress() != null
                    ? request.getRemoteAddress().getAddress().getHostAddress() : "unknown");

            log.info("Inbound request: {} {} from {} [requestId={}, traceId={}]",
                    request.getMethod(), request.getURI().getPath(),
                    MDC.get("remoteAddr"), requestId, traceId);
        } finally {
            MDC.clear();
        }

        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-Request-Id", requestId)
                .header("X-Trace-Id", traceId)
                .header("X-Start-Time", String.valueOf(startTime))
                .build();

        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(mutatedRequest)
                .build();

        return chain.filter(mutatedExchange)
                .doFinally(signalType -> {
                    long duration = System.currentTimeMillis() - startTime;
                    ServerHttpResponse response = mutatedExchange.getResponse();

                    try {
                        MDC.put("requestId", requestId);
                        MDC.put("traceId", traceId);
                        MDC.put("status", String.valueOf(response.getStatusCode().value()));
                        MDC.put("duration", String.valueOf(duration));

                        log.info("Outbound response: {} {} -> {} [{}ms, requestId={}, traceId={}]",
                                request.getMethod(), request.getURI().getPath(),
                                response.getStatusCode(), duration, requestId, traceId);

                        auditLog.info("AUDIT requestId={}, traceId={}, method={}, path={}, status={}, duration={}ms, time={}",
                                requestId, traceId, request.getMethod(), request.getURI().getPath(),
                                response.getStatusCode().value(), duration, Instant.now());
                    } finally {
                        MDC.clear();
                    }
                });
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
