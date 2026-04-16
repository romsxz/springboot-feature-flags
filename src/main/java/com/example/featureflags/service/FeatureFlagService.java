package com.example.featureflags.service;

import com.example.featureflags.dto.FeatureFlagRequest;
import com.example.featureflags.dto.FeatureFlagResponse;

import java.util.List;

/**
 * Core service contract for Feature Flag management and evaluation.
 *
 * <p>This interface is intentionally minimal and focused on two responsibilities:
 * <ol>
 *   <li><b>Evaluation</b> – answering "is this feature enabled?" at runtime</li>
 *   <li><b>Management</b> – CRUD operations for flag lifecycle</li>
 * </ol>
 *
 * <p><b>Industry note:</b> In large organizations, flag evaluation is often extracted into
 * a dedicated SDK (e.g., LaunchDarkly, Unleash, Flagsmith) that handles caching, streaming
 * updates, and analytics. The patterns shown here form the conceptual foundation of those tools.
 */
public interface FeatureFlagService {

    // ─────────────────────── EVALUATION ───────────────────────

    /**
     * Simple boolean check: is this feature globally enabled?
     *
     * <p>Use this for features without user segmentation (e.g., maintenance mode,
     * kill switches, or fully-rolled-out features awaiting cleanup).
     *
     * @param flagName SCREAMING_SNAKE_CASE flag identifier
     * @return {@code true} if the flag exists, is enabled, and rollout = 100%
     */
    boolean isEnabled(String flagName);

    /**
     * Percentage-rollout check: is this feature enabled for a specific user?
     *
     * <p>Uses consistent hashing on {@code userId + flagName} so the same user
     * always gets the same experience (sticky sessions). This is the foundation of
     * canary releases and A/B testing.
     *
     * @param flagName SCREAMING_SNAKE_CASE flag identifier
     * @param userId   any stable user identifier (UUID, email hash, session ID)
     * @return {@code true} if the flag is enabled AND the user falls within the rollout %
     */
    boolean isEnabledForUser(String flagName, String userId);

    // ─────────────────────── MANAGEMENT ───────────────────────

    List<FeatureFlagResponse> getAllFlags();

    List<FeatureFlagResponse> getEnabledFlags();

    FeatureFlagResponse getFlagById(Long id);

    FeatureFlagResponse getFlagByName(String name);

    FeatureFlagResponse createFlag(FeatureFlagRequest request);

    FeatureFlagResponse updateFlag(Long id, FeatureFlagRequest request);

    FeatureFlagResponse toggleFlag(Long id);

    void deleteFlag(Long id);
}
