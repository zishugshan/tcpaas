package com.imscpaas.auth.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<ErrorResponse> handleAuthException(AuthException ex, WebRequest request) {
        log.warn("Auth exception: {} (code: {})", ex.getMessage(), ex.getErrorCode());
        return buildErrorResponse(ex.getStatus(), ex.getErrorCode(), ex.getMessage(), request, ex.getDetails());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, WebRequest request) {
        log.warn("Bad credentials: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
            "Invalid email or password", request, null);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED",
            "Account is disabled", request, null);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handleLocked(LockedException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED",
            "Account is locked due to too many failed attempts", request, null);
    }

    @ExceptionHandler(AccountExpiredException.class)
    public ResponseEntity<ErrorResponse> handleExpired(AccountExpiredException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.FORBIDDEN, "ACCOUNT_EXPIRED",
            "Account has expired", request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, WebRequest request) {
        log.warn("Access denied: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
            "You do not have permission to access this resource", request, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, WebRequest request) {
        log.warn("Authentication failed: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_FAILED",
            "Authentication failed", request, null);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UsernameNotFoundException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
            ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, WebRequest request) {
        Map<String, List<String>> errors = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.groupingBy(
                FieldError::getField,
                Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())
            ));

        List<Map<String, String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> {
                Map<String, String> fieldError = new HashMap<>();
                fieldError.put("field", error.getField());
                fieldError.put("message", error.getDefaultMessage());
                fieldError.put("rejectedValue", String.valueOf(error.getRejectedValue()));
                return fieldError;
            })
            .collect(Collectors.toList());

        log.warn("Validation errors: {}", errors);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
            "Validation failed", request, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
            .map(v -> {
                Map<String, String> violation = new HashMap<>();
                violation.put("field", v.getPropertyPath().toString());
                violation.put("message", v.getMessage());
                return violation;
            })
            .collect(Collectors.toList());

        return buildErrorResponse(HttpStatus.BAD_REQUEST, "CONSTRAINT_VIOLATION",
            "Constraint violation", request, violations);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex, WebRequest request) {
        log.warn("Illegal argument: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
            ex.getMessage(), request, null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException ex, WebRequest request) {
        log.warn("Message not readable: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
            "Request body is malformed or missing", request, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "MISSING_PARAMETER",
            "Required parameter '" + ex.getParameterName() + "' is missing", request, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "TYPE_MISMATCH",
            "Parameter '" + ex.getName() + "' has invalid value: '" + ex.getValue() + "'", request, null);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoHandler(NoHandlerFoundException ex, WebRequest request) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, "NOT_FOUND",
            "The requested endpoint was not found: " + ex.getRequestURL(), request, null);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex, WebRequest request) {
        log.error("Unexpected runtime exception: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
            "An unexpected error occurred", request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAllUncaught(Exception ex, WebRequest request) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
            "An unexpected error occurred", request, null);
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String code,
                                                              String message, WebRequest request, Object details) {
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(status.value())
            .error(status.getReasonPhrase())
            .code(code)
            .message(message)
            .path(request.getDescription(false).replace("uri=", ""))
            .details(details)
            .traceId(java.util.UUID.randomUUID().toString())
            .build();

        return new ResponseEntity<>(error, status);
    }

    public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        Object details,
        String traceId
    ) {
        public static ErrorResponseBuilder builder() {
            return new ErrorResponseBuilder();
        }

        public static class ErrorResponseBuilder {
            private Instant timestamp;
            private int status;
            private String error;
            private String code;
            private String message;
            private String path;
            private Object details;
            private String traceId;

            ErrorResponseBuilder() {}

            public ErrorResponseBuilder timestamp(Instant timestamp) {
                this.timestamp = timestamp; return this;
            }
            public ErrorResponseBuilder status(int status) {
                this.status = status; return this;
            }
            public ErrorResponseBuilder error(String error) {
                this.error = error; return this;
            }
            public ErrorResponseBuilder code(String code) {
                this.code = code; return this;
            }
            public ErrorResponseBuilder message(String message) {
                this.message = message; return this;
            }
            public ErrorResponseBuilder path(String path) {
                this.path = path; return this;
            }
            public ErrorResponseBuilder details(Object details) {
                this.details = details; return this;
            }
            public ErrorResponseBuilder traceId(String traceId) {
                this.traceId = traceId; return this;
            }
            public ErrorResponse build() {
                return new ErrorResponse(timestamp, status, error, code, message, path, details, traceId);
            }
        }
    }
}
