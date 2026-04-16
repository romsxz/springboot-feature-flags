package com.example.featureflags.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Represents a single Feature Flag record in the database.
 *
 * <p><b>Why persist flags in a database?</b><br>
 * Storing flags in a database (vs. config files) enables runtime toggling without any
 * redeployment, supports audit trails, and allows flag state to be shared across all
 * application instances in a clustered/distributed environment.
 *
 * <p><b>Field explanations:</b>
 * <ul>
 *   <li>{@code name} – Unique identifier used in code (e.g. "PRODUCT_SEARCH"). Convention:
 *       SCREAMING_SNAKE_CASE.
 *   <li>{@code enabled} – Master switch. {@code false} disables the feature entirely.
 *   <li>{@code rolloutPercentage} – 0–100. When < 100, only that percentage of users see
 *       the feature (canary / gradual rollout). Ignored when {@code enabled = false}.
 *   <li>{@code environment} – Optional tag (dev/staging/prod). Useful for environment-aware
 *       flag management in multi-environment pipelines.
 *   <li>{@code description} – Human-readable explanation for the flag. Essential for team
 *       communication and flag hygiene (knowing when to remove a flag).
 * </ul>
 */
@Entity
@Table(name = "feature_flags", indexes = {
        @Index(name = "idx_feature_flag_name", columnList = "name", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeatureFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Unique name used to reference this flag in code.
     * Convention: SCREAMING_SNAKE_CASE (e.g. PRODUCT_SEARCH, BETA_CHECKOUT).
     */
    @Column(name = "name", unique = true, nullable = false, length = 100)
    private String name;

    /**
     * Human-readable purpose of this flag.
     * Good flag hygiene: always explain WHY the flag exists and WHEN it should be removed.
     */
    @Column(name = "description", length = 500)
    private String description;

    /**
     * Master on/off switch for the feature.
     */
    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    /**
     * Percentage of users (0–100) who should receive this feature.
     * Used for gradual/canary rollouts. 100 = all users.
     * Only evaluated when {@code enabled = true}.
     */
    @Column(name = "rollout_percentage", nullable = false)
    @Builder.Default
    private int rolloutPercentage = 100;

    /**
     * Optional environment tag (e.g. "dev", "staging", "prod").
     * Allows environment-aware dashboards and filtering.
     */
    @Column(name = "environment", length = 50)
    @Builder.Default
    private String environment = "all";

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
