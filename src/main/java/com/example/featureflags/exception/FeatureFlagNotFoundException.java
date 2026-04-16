package com.example.featureflags.exception;

/**
 * Thrown when a requested feature flag does not exist in the database.
 * Maps to HTTP 404 Not Found.
 */
public class FeatureFlagNotFoundException extends RuntimeException {

    public FeatureFlagNotFoundException(String message) {
        super(message);
    }
}
