package com.example.featureflags.exception;

import com.example.featureflags.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Centralised exception handler that maps application exceptions to consistent HTTP responses.
 *
 * <p>Using {@code @RestControllerAdvice} ensures all exceptions produce the same
 * {@link ApiResponse} envelope, regardless of which controller threw them.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Feature flag not found → 404 Not Found
     */
    @ExceptionHandler(FeatureFlagNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(FeatureFlagNotFoundException ex) {
        log.warn("Feature flag not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Feature flag not found", ex.getMessage()));
    }

    /**
     * Feature is disabled → 503 Service Unavailable
     *
     * <p>503 is the appropriate status because the endpoint exists but the feature
     * is intentionally not available at this time (it may be re-enabled later).
     */
    @ExceptionHandler(FeatureDisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleFeatureDisabled(FeatureDisabledException ex) {
        log.info("Blocked request – feature flag [{}] is disabled: {}", ex.getFlagName(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error(
                        "Feature [" + ex.getFlagName() + "] is currently disabled",
                        ex.getMessage()));
    }

    /**
     * Duplicate flag name → 409 Conflict
     */
    @ExceptionHandler(DuplicateFlagNameException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(DuplicateFlagNameException ex) {
        log.warn("Duplicate flag name: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Duplicate flag name", ex.getMessage()));
    }

    /**
     * Bean validation failure → 400 Bad Request
     * Aggregates all field errors into one message.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("Validation failed: {}", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Validation failed", errors));
    }

    /**
     * Catch-all for unexpected exceptions → 500 Internal Server Error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("An unexpected error occurred", ex.getMessage()));
    }
}
