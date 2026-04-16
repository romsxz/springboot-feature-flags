package com.example.featureflags.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response for a feature flag evaluation query.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Result of evaluating whether a feature flag is enabled for a context")
public class FlagCheckResponse {

    @Schema(description = "The flag name that was evaluated", example = "PRODUCT_SEARCH")
    private String flagName;

    @Schema(description = "Whether the feature is enabled in this context", example = "true")
    private boolean enabled;

    @Schema(description = "The user ID evaluated (null for simple checks)", example = "user-123")
    private String userId;

    @Schema(description = "Explanation of why the flag evaluated to this result")
    private String reason;

    @Schema(description = "Current rollout percentage of the flag", example = "50")
    private int rolloutPercentage;
}
