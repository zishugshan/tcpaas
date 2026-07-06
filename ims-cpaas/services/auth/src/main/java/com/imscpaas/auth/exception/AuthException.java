package com.imscpaas.auth.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AuthException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final Object details;

    public AuthException(String message) {
        super(message);
        this.status = HttpStatus.BAD_REQUEST;
        this.errorCode = "AUTH_ERROR";
        this.details = null;
    }

    public AuthException(String message, HttpStatus status) {
        super(message);
        this.status = status;
        this.errorCode = "AUTH_ERROR";
        this.details = null;
    }

    public AuthException(String message, Throwable cause) {
        super(message, cause);
        this.status = HttpStatus.INTERNAL_SERVER_ERROR;
        this.errorCode = "AUTH_INTERNAL_ERROR";
        this.details = null;
    }

    public AuthException(String message, String errorCode, HttpStatus status) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
        this.details = null;
    }

    public AuthException(String message, String errorCode, HttpStatus status, Object details) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
        this.details = details;
    }

    public static AuthException invalidCredentials() {
        return new AuthException("Invalid email or password", "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED);
    }

    public static AuthException accountLocked() {
        return new AuthException("Account is locked due to too many failed attempts", "ACCOUNT_LOCKED", HttpStatus.FORBIDDEN);
    }

    public static AuthException accountDisabled() {
        return new AuthException("Account is disabled", "ACCOUNT_DISABLED", HttpStatus.FORBIDDEN);
    }

    public static AuthException tokenExpired() {
        return new AuthException("Token has expired", "TOKEN_EXPIRED", HttpStatus.UNAUTHORIZED);
    }

    public static AuthException tokenInvalid() {
        return new AuthException("Token is invalid", "TOKEN_INVALID", HttpStatus.UNAUTHORIZED);
    }

    public static AuthException unauthorized() {
        return new AuthException("Unauthorized access", "UNAUTHORIZED", HttpStatus.UNAUTHORIZED);
    }

    public static AuthException forbidden() {
        return new AuthException("Access denied", "FORBIDDEN", HttpStatus.FORBIDDEN);
    }

    public static AuthException duplicateEmail(String email) {
        return new AuthException("Email already registered: " + email, "DUPLICATE_EMAIL", HttpStatus.CONFLICT);
    }

    public static AuthException userNotFound() {
        return new AuthException("User not found", "USER_NOT_FOUND", HttpStatus.NOT_FOUND);
    }

    public static AuthException passwordPolicyViolation() {
        return new AuthException("Password does not meet security requirements", "PASSWORD_POLICY_VIOLATION", HttpStatus.BAD_REQUEST);
    }
}
