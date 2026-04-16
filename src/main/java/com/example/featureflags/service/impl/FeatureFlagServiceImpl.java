package com.example.featureflags.service.impl;

import com.example.featureflags.dto.FeatureFlagRequest;
import com.example.featureflags.dto.FeatureFlagResponse;
import com.example.featureflags.entity.FeatureFlag;
import com.example.featureflags.exception.DuplicateFlagNameException;
import com.example.featureflags.exception.FeatureFlagNotFoundException;
import com.example.featureflags.repository.FeatureFlagRepository;
import com.example.featureflags.service.FeatureFlagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Production-grade implementation of {@link FeatureFlagService}.
 *
 * <h3>Percentage Rollout Algorithm</h3>
 * <p>For canary releases, we need a <em>stable</em> assignment: the same user must
 * always see the same experience regardless of which server handles the request.
 *
 * <p>Approach: Compute a deterministic integer from {@code hash(userId + ":" + flagName)}
 * and map it to the range [0, 100). If that value < rolloutPercentage, the user is "in".
 *
 * <pre>
 *   bucket = Math.abs((userId + ":" + flagName).hashCode()) % 100;
 *   return bucket < rolloutPercentage;
 * </pre>
 *
 * <p>This is functionally equivalent to what LaunchDarkly, Unleash, and Flagsmith do
 * internally, with production systems using MurmurHash3 or xxHash for better distribution.
 *
 * <h3>Caching Consideration (Production)</h3>
 * <p>In production, wrap {@link #isEnabled} and {@link #isEnabledForUser} with a short-TTL
 * cache (Redis / Caffeine) to avoid a DB round-trip on every request:
 * <pre>
 *   &#64;Cacheable(value = "featureFlags", key = "#flagName")
 *   public boolean isEnabled(String flagName) { ... }
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeatureFlagServiceImpl implements FeatureFlagService {

    private final FeatureFlagRepository repository;

    // ─────────────────────────── EVALUATION ───────────────────────────

    @Override
    public boolean isEnabled(String flagName) {
        return repository.findByName(flagName)
                .map(flag -> {
                    if (!flag.isEnabled()) {
                        log.debug("Feature flag [{}] is DISABLED", flagName);
                        return false;
                    }
                    if (flag.getRolloutPercentage() < 100) {
                        log.debug("Feature flag [{}] is partially rolled out ({}%). Use isEnabledForUser() for user targeting.",
                                flagName, flag.getRolloutPercentage());
                        return false;
                    }
                    log.debug("Feature flag [{}] is ENABLED (100% rollout)", flagName);
                    return true;
                })
                .orElseGet(() -> {
                    log.warn("Feature flag [{}] not found – defaulting to DISABLED (fail-safe)", flagName);
                    return false;
                });
    }

    @Override
    public boolean isEnabledForUser(String flagName, String userId) {
        return repository.findByName(flagName)
                .map(flag -> {
                    if (!flag.isEnabled()) {
                        log.debug("Feature flag [{}] is DISABLED globally – user [{}] excluded", flagName, userId);
                        return false;
                    }
                    if (flag.getRolloutPercentage() >= 100) {
                        log.debug("Feature flag [{}] at 100% rollout – user [{}] included", flagName, userId);
                        return true;
                    }

                    int bucket = computeUserBucket(userId, flagName);
                    boolean inRollout = bucket < flag.getRolloutPercentage();
                    log.debug("Feature flag [{}] – user [{}] bucket={}, rollout={}% → {}",
                            flagName, userId, bucket, flag.getRolloutPercentage(),
                            inRollout ? "ENABLED" : "DISABLED");
                    return inRollout;
                })
                .orElseGet(() -> {
                    log.warn("Feature flag [{}] not found – user [{}] defaults to DISABLED", flagName, userId);
                    return false;
                });
    }

    /**
     * Deterministically maps a (userId, flagName) pair to an integer bucket in [0, 100).
     *
     * <p>Using Java's {@code String.hashCode()} here for simplicity. In production,
     * prefer MurmurHash3 for better uniformity across the 0–99 range.
     */
    private int computeUserBucket(String userId, String flagName) {
        String key = userId + ":" + flagName;
        return Math.abs(key.hashCode()) % 100;
    }

    // ─────────────────────────── MANAGEMENT ───────────────────────────

    @Override
    public List<FeatureFlagResponse> getAllFlags() {
        return repository.findAll().stream()
                .map(FeatureFlagResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public List<FeatureFlagResponse> getEnabledFlags() {
        return repository.findByEnabledTrue().stream()
                .map(FeatureFlagResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public FeatureFlagResponse getFlagById(Long id) {
        return FeatureFlagResponse.from(findOrThrow(id));
    }

    @Override
    public FeatureFlagResponse getFlagByName(String name) {
        return repository.findByName(name)
                .map(FeatureFlagResponse::from)
                .orElseThrow(() -> new FeatureFlagNotFoundException(
                        "Feature flag not found with name: " + name));
    }

    @Override
    @Transactional
    public FeatureFlagResponse createFlag(FeatureFlagRequest request) {
        if (repository.existsByName(request.getName())) {
            throw new DuplicateFlagNameException(
                    "A feature flag with name [" + request.getName() + "] already exists");
        }
        FeatureFlag flag = FeatureFlag.builder()
                .name(request.getName())
                .description(request.getDescription())
                .enabled(request.isEnabled())
                .rolloutPercentage(request.getRolloutPercentage())
                .environment(request.getEnvironment())
                .build();
        FeatureFlag saved = repository.save(flag);
        log.info("Created feature flag [{}] – enabled={}, rollout={}%",
                saved.getName(), saved.isEnabled(), saved.getRolloutPercentage());
        return FeatureFlagResponse.from(saved);
    }

    @Override
    @Transactional
    public FeatureFlagResponse updateFlag(Long id, FeatureFlagRequest request) {
        FeatureFlag flag = findOrThrow(id);

        if (!flag.getName().equals(request.getName()) && repository.existsByName(request.getName())) {
            throw new DuplicateFlagNameException(
                    "A feature flag with name [" + request.getName() + "] already exists");
        }
        flag.setName(request.getName());
        flag.setDescription(request.getDescription());
        flag.setEnabled(request.isEnabled());
        flag.setRolloutPercentage(request.getRolloutPercentage());
        flag.setEnvironment(request.getEnvironment());

        FeatureFlag updated = repository.save(flag);
        log.info("Updated feature flag [{}] – enabled={}, rollout={}%",
                updated.getName(), updated.isEnabled(), updated.getRolloutPercentage());
        return FeatureFlagResponse.from(updated);
    }

    @Override
    @Transactional
    public FeatureFlagResponse toggleFlag(Long id) {
        FeatureFlag flag = findOrThrow(id);
        boolean newState = !flag.isEnabled();
        flag.setEnabled(newState);
        FeatureFlag saved = repository.save(flag);
        log.info("Toggled feature flag [{}] → {}", saved.getName(), newState ? "ENABLED" : "DISABLED");
        return FeatureFlagResponse.from(saved);
    }

    @Override
    @Transactional
    public void deleteFlag(Long id) {
        FeatureFlag flag = findOrThrow(id);
        repository.delete(flag);
        log.info("Deleted feature flag [{}]", flag.getName());
    }

    private FeatureFlag findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new FeatureFlagNotFoundException(
                        "Feature flag not found with id: " + id));
    }
}
