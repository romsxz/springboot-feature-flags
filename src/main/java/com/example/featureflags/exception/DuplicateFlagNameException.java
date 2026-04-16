package com.example.featureflags.exception;

/**
 * Thrown when attempting to create a feature flag with a name that already exists.
 * Maps to HTTP 409 Conflict.
 */
public class DuplicateFlagNameException extends RuntimeException {

    public DuplicateFlagNameException(String message) {
        super(message);
    }
}
