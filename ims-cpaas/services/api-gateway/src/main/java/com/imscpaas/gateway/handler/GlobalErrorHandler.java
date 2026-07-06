package com.imscpaas.gateway.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.imscpaas.gateway.model.ApiError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Configuration
public class GlobalErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalErrorHandler.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        ApiError error = resolveError(ex, exchange.getRequest().getURI().getPath());

        log.error("Global error handler: status={}, path={}, error={}",
                error.getStatus(), error.getPath(), ex.getMessage(), ex);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(error);
        } catch (JsonProcessingException e) {
            bytes = ("{\"status\":500,\"error\":\"Internal Server Error\","
                    + "\"message\":\"An unexpected error occurred\"}").getBytes(StandardCharsets.UTF_8);
        }

        response.setStatusCode(HttpStatus.resolve(error.getStatus()));
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    private ApiError resolveError(Throwable ex, String path) {
        if (ex instanceof ResponseStatusException rse) {
            HttpStatus status = HttpStatus.resolve(rse.getStatusCode().value());
            if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
            return ApiError.builder()
                    .status(status.value())
                    .error(status.getReasonPhrase())
                    .message(rse.getReason() != null ? rse.getReason() : status.getReasonPhrase())
                    .path(path)
                    .timestamp(Instant.now())
                    .build();
        }

        if (ex instanceof NotFoundException) {
            return ApiError.builder()
                    .status(HttpStatus.NOT_FOUND.value())
                    .error("Not Found")
                    .message("The requested resource was not found")
                    .path(path)
                    .timestamp(Instant.now())
                    .build();
        }

        if (ex instanceof IllegalArgumentException iae) {
            return ApiError.builder()
                    .status(HttpStatus.BAD_REQUEST.value())
                    .error("Bad Request")
                    .message(iae.getMessage())
                    .path(path)
                    .timestamp(Instant.now())
                    .build();
        }

        return ApiError.builder()
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal Server Error")
                .message("An unexpected error occurred")
                .path(path)
                .timestamp(Instant.now())
                .build();
    }
}
