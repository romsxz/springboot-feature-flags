package com.example.featureflags.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for creating or updating a Feature Flag.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request body for creating or updating a feature flag")
public class FeatureFlagRequest {

    @NotBlank(message = "Flag name must not be blank")
    @Size(min = 2, max = 100, message = "Flag name must be between 2 and 100 characters")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]*$",
             message = "Flag name must be SCREAMING_SNAKE_CASE (e.g. PRODUCT_SEARCH)")
    @Schema(
        description = "Unique flag identifier in SCREAMING_SNAKE_CASE convention",
        example = "PRODUCT_SEARCH",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Schema(
        description = "Human-readable explanation of the flag's purpose and planned removal date",
        example = "Enables the new ElasticSearch-powered product search. Remove after full rollout in Q3 2025."
    )
    private String description;

    @Schema(
        description = "Master on/off switch for the feature",
        example = "true",
        defaultValue = "false"
    )
    private boolean enabled;

    @Min(value = 0, message = "Rollout percentage must be at least 0")
    @Max(value = 100, message = "Rollout percentage must be at most 100")
    @Schema(
        description = "Percentage of users (0-100) who receive this feature. 100 = everyone. Used for canary/gradual rollouts.",
        example = "25",
        defaultValue = "100"
    )
    @Builder.Default
    private int rolloutPercentage = 100;

    @Size(max = 50, message = "Environment must not exceed 50 characters")
    @Schema(
        description = "Target environment tag. Use 'all' for all environments.",
        example = "prod",
        allowableValues = {"dev", "staging", "prod", "all"},
        defaultValue = "all"
    )
    @Builder.Default
    private String environment = "all";
}
