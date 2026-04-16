package com.example.featureflags.controller;

import com.example.featureflags.dto.ApiResponse;
import com.example.featureflags.dto.FeatureFlagRequest;
import com.example.featureflags.dto.FeatureFlagResponse;
import com.example.featureflags.dto.FlagCheckResponse;
import com.example.featureflags.service.FeatureFlagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing Feature Flags.
 *
 * <p>This controller provides the administrative plane for feature flag management:
 * creating flags, toggling them, viewing all flags, and evaluating flags for specific users.
 *
 * <p>In a real system, write operations (create/update/delete/toggle) would be protected
 * by role-based access control (e.g., ROLE_ADMIN) via Spring Security.
 */
@RestController
@RequestMapping("/api/v1/flags")
@RequiredArgsConstructor
@Tag(name = "Feature Flag Management",
     description = "Administrative CRUD and evaluation endpoints for feature flags. " +
                   "Use these to create, toggle, and inspect flags at runtime.")
public class FeatureFlagController {

    private final FeatureFlagService featureFlagService;

    // ─────────────────────── READ OPERATIONS ───────────────────────

    @GetMapping
    @Operation(
        summary = "List all feature flags",
        description = "Returns all flags regardless of enabled state. Useful for admin dashboards."
    )
    public ResponseEntity<ApiResponse<List<FeatureFlagResponse>>> getAllFlags() {
        List<FeatureFlagResponse> flags = featureFlagService.getAllFlags();
        return ResponseEntity.ok(ApiResponse.success(flags,
                "Retrieved " + flags.size() + " feature flag(s)"));
    }

    @GetMapping("/enabled")
    @Operation(
        summary = "List enabled feature flags",
        description = "Returns only flags that are currently enabled. " +
                      "Useful for clients that need to know which features are active."
    )
    public ResponseEntity<ApiResponse<List<FeatureFlagResponse>>> getEnabledFlags() {
        List<FeatureFlagResponse> flags = featureFlagService.getEnabledFlags();
        return ResponseEntity.ok(ApiResponse.success(flags,
                "Retrieved " + flags.size() + " enabled feature flag(s)"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get feature flag by ID")
    public ResponseEntity<ApiResponse<FeatureFlagResponse>> getFlagById(
            @PathVariable @Parameter(description = "Database ID of the flag", example = "1") Long id) {
        return ResponseEntity.ok(ApiResponse.success(featureFlagService.getFlagById(id)));
    }

    @GetMapping("/name/{name}")
    @Operation(
        summary = "Get feature flag by name",
        description = "Look up a flag using its SCREAMING_SNAKE_CASE name identifier."
    )
    public ResponseEntity<ApiResponse<FeatureFlagResponse>> getFlagByName(
            @PathVariable @Parameter(description = "Flag name", example = "PRODUCT_SEARCH") String name) {
        return ResponseEntity.ok(ApiResponse.success(featureFlagService.getFlagByName(name)));
    }

    // ─────────────────────── EVALUATION ───────────────────────

    @GetMapping("/{name}/check")
    @Operation(
        summary = "Check if a flag is globally enabled",
        description = """
            Evaluates a feature flag for the global context (no user targeting).
            Returns `enabled: true` only when the flag is ON **and** rolloutPercentage = 100.
            For per-user evaluation (canary rollouts), use the `/check/user/{userId}` endpoint.
            """
    )
    public ResponseEntity<ApiResponse<FlagCheckResponse>> checkFlag(
            @PathVariable @Parameter(description = "Flag name", example = "PRODUCT_SEARCH") String name) {
        boolean enabled = featureFlagService.isEnabled(name);
        FlagCheckResponse result = FlagCheckResponse.builder()
                .flagName(name)
                .enabled(enabled)
                .reason(enabled ? "Flag is enabled with 100% rollout" : "Flag is disabled or partially rolled out")
                .build();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{name}/check/user/{userId}")
    @Operation(
        summary = "Check if a flag is enabled for a specific user",
        description = """
            Evaluates whether a particular user should receive a feature.
            
            Uses **consistent hashing** (hash(userId + flagName) % 100) to deterministically
            assign users to buckets. The same user always gets the same result for a given
            rollout percentage — this is the foundation of canary releases and A/B testing.
            
            **Example:** If rolloutPercentage = 25, approximately 25% of your user base will
            receive `enabled: true`, with consistent assignment per user.
            """
    )
    public ResponseEntity<ApiResponse<FlagCheckResponse>> checkFlagForUser(
            @PathVariable @Parameter(description = "Flag name", example = "BETA_CHECKOUT") String name,
            @PathVariable @Parameter(description = "Stable user identifier (UUID, email hash, etc.)", example = "user-abc-123") String userId) {
        boolean enabled = featureFlagService.isEnabledForUser(name, userId);
        FlagCheckResponse result = FlagCheckResponse.builder()
                .flagName(name)
                .enabled(enabled)
                .userId(userId)
                .reason(enabled
                        ? "User is within the rollout percentage for this flag"
                        : "User is outside the rollout percentage, or flag is disabled")
                .build();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // ─────────────────────── WRITE OPERATIONS ───────────────────────

    @PostMapping
    @Operation(
        summary = "Create a new feature flag",
        description = """
            Creates a new feature flag. Flag names must be SCREAMING_SNAKE_CASE (e.g. MY_FEATURE).
            
            **Best practices:**
            - Always include a description explaining WHY the flag exists
            - Set an explicit rolloutPercentage (defaults to 100)
            - Start with `enabled: false` for new features; enable when ready to release
            """
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Flag created successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid request payload")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Flag name already exists")
    public ResponseEntity<ApiResponse<FeatureFlagResponse>> createFlag(
            @Valid @RequestBody FeatureFlagRequest request) {
        FeatureFlagResponse created = featureFlagService.createFlag(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Feature flag created successfully"));
    }

    @PutMapping("/{id}")
    @Operation(
        summary = "Update an existing feature flag",
        description = "Replaces all fields of the flag. Use PATCH /toggle for simple on/off switching."
    )
    public ResponseEntity<ApiResponse<FeatureFlagResponse>> updateFlag(
            @PathVariable Long id,
            @Valid @RequestBody FeatureFlagRequest request) {
        FeatureFlagResponse updated = featureFlagService.updateFlag(id, request);
        return ResponseEntity.ok(ApiResponse.success(updated, "Feature flag updated successfully"));
    }

    @PatchMapping("/{id}/toggle")
    @Operation(
        summary = "Toggle a feature flag on or off",
        description = """
            Flips the `enabled` state of a flag. This is the **kill switch** operation.
            
            In production outages, operators call this endpoint to instantly disable a
            problematic feature without any code deployment or server restart.
            """
    )
    public ResponseEntity<ApiResponse<FeatureFlagResponse>> toggleFlag(
            @PathVariable @Parameter(description = "Database ID of the flag to toggle", example = "1") Long id) {
        FeatureFlagResponse toggled = featureFlagService.toggleFlag(id);
        String status = toggled.isEnabled() ? "ENABLED" : "DISABLED";
        return ResponseEntity.ok(ApiResponse.success(toggled,
                "Feature flag [" + toggled.getName() + "] is now " + status));
    }

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete a feature flag",
        description = """
            Permanently removes a feature flag. Use this for **flag cleanup** after a
            feature has been fully rolled out and the flag guard removed from code.
            
            Flag hygiene is critical: stale flags accumulate technical debt. A flag that is
            always-on and never removed adds unnecessary overhead to every check.
            """
    )
    public ResponseEntity<ApiResponse<Void>> deleteFlag(@PathVariable Long id) {
        featureFlagService.deleteFlag(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Feature flag deleted successfully"));
    }
}
