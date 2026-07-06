package com.tcpaas.ims.adapter.exception;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SipException.class)
    public ResponseEntity<Map<String, Object>> handleSipException(SipException ex) {
        log.error("SIP error: {} (status={})", ex.getMessage(), ex.getSipStatusCode(), ex);
        return buildErrorResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(),
                Map.of("sipStatusCode", ex.getSipStatusCode()));
    }

    @ExceptionHandler(DiameterException.class)
    public ResponseEntity<Map<String, Object>> handleDiameterException(DiameterException ex) {
        log.error("Diameter error: {} (resultCode={})", ex.getMessage(), ex.getResultCode(), ex);
        return buildErrorResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(),
                Map.of("diameterResultCode", ex.getResultCode()));
    }

    @ExceptionHandler(MediaException.class)
    public ResponseEntity<Map<String, Object>> handleMediaException(MediaException ex) {
        log.error("Media error: {}", ex.getMessage(), ex);
        return buildErrorResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(RegistrationException.class)
    public ResponseEntity<Map<String, Object>> handleRegistrationException(RegistrationException ex) {
        log.error("Registration error: {} (sipStatus={}, diaResult={})",
                ex.getMessage(), ex.getSipStatusCode(), ex.getDiameterResultCode(), ex);
        return buildErrorResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(),
                Map.of("sipStatusCode", ex.getSipStatusCode(),
                        "diameterResultCode", ex.getDiameterResultCode()));
    }

    @ExceptionHandler(ImsAdapterException.class)
    public ResponseEntity<Map<String, Object>> handleImsAdapterException(ImsAdapterException ex) {
        log.error("IMS Adapter error: {}", ex.getMessage(), ex);
        return buildErrorResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(WebExchangeBindException ex) {
        Map<String, Object> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e ->
                errors.put(e.getField(), e.getDefaultMessage()));
        log.warn("Validation error: {}", errors);
        return buildErrorResponse(400, "VALIDATION_ERROR", "Request validation failed", errors);
    }

    @ExceptionHandler(StatusRuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleGrpcError(StatusRuntimeException ex) {
        log.error("gRPC error: {} (code={})", ex.getMessage(), ex.getStatus().getCode());
        HttpStatus httpStatus = switch (ex.getStatus().getCode()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST;
            case ALREADY_EXISTS -> HttpStatus.CONFLICT;
            case PERMISSION_DENIED -> HttpStatus.FORBIDDEN;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case DEADLINE_EXCEEDED -> HttpStatus.REQUEST_TIMEOUT;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return buildErrorResponse(httpStatus.value(), "GRPC_" + ex.getStatus().getCode(),
                ex.getMessage(), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return buildErrorResponse(500, "INTERNAL_ERROR", "An unexpected error occurred", null);
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            int status, String code, String message, Map<String, Object> details) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status);
        body.put("error", code);
        body.put("message", message);
        if (details != null && !details.isEmpty()) {
            body.put("details", details);
        }
        return ResponseEntity.status(status).body(body);
    }
}
