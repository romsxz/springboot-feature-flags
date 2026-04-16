package com.example.featureflags.dto;

import com.example.featureflags.entity.FeatureFlag;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for Feature Flag data.
 * Separates the API contract from the internal entity model.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Feature flag details returned by the API")
public class FeatureFlagResponse {

    @Schema(description = "Unique database identifier", example = "1")
    private Long id;

    @Schema(description = "Flag name in SCREAMING_SNAKE_CASE", example = "PRODUCT_SEARCH")
    private String name;

    @Schema(description = "Human-readable description of the flag's purpose")
    private String description;

    @Schema(description = "Whether the feature is currently active", example = "true")
    private boolean enabled;

    @Schema(description = "Percentage of users receiving this feature (0-100)", example = "100")
    private int rolloutPercentage;

    @Schema(description = "Target environment", example = "prod")
    private String environment;

    @Schema(description = "Timestamp when the flag was created")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp of the last update")
    private LocalDateTime updatedAt;

    /**
     * Factory method for clean entity-to-DTO conversion.
     */
    public static FeatureFlagResponse from(FeatureFlag flag) {
        return FeatureFlagResponse.builder()
                .id(flag.getId())
                .name(flag.getName())
                .description(flag.getDescription())
                .enabled(flag.isEnabled())
                .rolloutPercentage(flag.getRolloutPercentage())
                .environment(flag.getEnvironment())
                .createdAt(flag.getCreatedAt())
                .updatedAt(flag.getUpdatedAt())
                .build();
    }
}
