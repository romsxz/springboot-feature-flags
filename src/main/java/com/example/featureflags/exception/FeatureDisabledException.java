package com.example.featureflags.exception;

import lombok.Getter;

/**
 * Thrown by {@link com.example.featureflags.aspect.FeatureFlagAspect} when a feature flag
 * is disabled and an annotated method is called.
 *
 * <p>This acts as a <b>kill switch</b> – if a problematic feature is toggled off in
 * production, this exception immediately surfaces to the caller without executing any
 * of the guarded method's business logic.
 *
 * <p>Maps to HTTP 503 Service Unavailable (feature temporarily unavailable).
 */
@Getter
public class FeatureDisabledException extends RuntimeException {

    private final String flagName;

    public FeatureDisabledException(String flagName, String message) {
        super(message);
        this.flagName = flagName;
    }
}
