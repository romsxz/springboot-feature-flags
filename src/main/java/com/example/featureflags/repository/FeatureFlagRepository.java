package com.example.featureflags.repository;

import com.example.featureflags.entity.FeatureFlag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Feature Flag persistence operations.
 *
 * <p>In production systems, results from this repository are typically cached (Redis,
 * Caffeine, etc.) with a short TTL (e.g., 30s–5min) to avoid per-request database hits
 * while still allowing near-real-time flag updates.
 */
@Repository
public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, Long> {

    Optional<FeatureFlag> findByName(String name);

    boolean existsByName(String name);

    List<FeatureFlag> findByEnabledTrue();

    List<FeatureFlag> findByEnvironment(String environment);

    List<FeatureFlag> findByEnabledTrueAndEnvironment(String environment);

    /**
     * Efficiently toggle a flag's enabled state without loading the full entity.
     */
    @Modifying
    @Query("UPDATE FeatureFlag f SET f.enabled = :enabled WHERE f.id = :id")
    int updateEnabledById(@Param("id") Long id, @Param("enabled") boolean enabled);
}
