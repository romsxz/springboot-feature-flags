-- ─────────────────────────────────────────────────────────────────────────────────
-- Feature Flags Seed Data
-- Demonstrates a realistic set of flags across different rollout strategies.
-- ─────────────────────────────────────────────────────────────────────────────────

-- ─── PRODUCT_SEARCH ────────────────────────────────────────────────────────────
-- Pattern 1 demo: Entire endpoint gated by @FeatureToggle
-- Scenario: New ElasticSearch-powered product search replacing legacy keyword search
INSERT INTO feature_flags (name, description, enabled, rollout_percentage, environment)
VALUES (
    'PRODUCT_SEARCH',
    'Enables the new ElasticSearch-powered product search. Replaces legacy SQL LIKE queries. Remove flag after Q3 2025 full rollout.',
    true,
    100,
    'all'
);

-- ─── PRODUCT_RECOMMENDATIONS ───────────────────────────────────────────────────
-- Pattern 1 demo: @FeatureToggle with custom disabled message
-- Scenario: ML-based recommendation engine — disabled until model accuracy > 90%
INSERT INTO feature_flags (name, description, enabled, rollout_percentage, environment)
VALUES (
    'PRODUCT_RECOMMENDATIONS',
    'AI-powered product recommendations using collaborative filtering. Disabled until model validation complete.',
    false,
    100,
    'all'
);

-- ─── NEW_PRICING ───────────────────────────────────────────────────────────────
-- Pattern 2 demo: Programmatic inline check — branches between old/new algorithm
-- Scenario: Dynamic pricing engine with demand-based discounts
INSERT INTO feature_flags (name, description, enabled, rollout_percentage, environment)
VALUES (
    'NEW_PRICING',
    'Dynamic pricing algorithm v2 with real-time demand analysis and promotional discounts. Old engine remains fallback.',
    true,
    100,
    'all'
);

-- ─── BETA_CHECKOUT ─────────────────────────────────────────────────────────────
-- Pattern 3 demo: User-targeted canary rollout (50%)
-- Scenario: Redesigned checkout flow in gradual rollout — monitor conversion metrics
INSERT INTO feature_flags (name, description, enabled, rollout_percentage, environment)
VALUES (
    'BETA_CHECKOUT',
    'Redesigned one-page checkout with saved payment methods. Canary rollout at 50%. Compare conversion vs. control group.',
    true,
    50,
    'prod'
);

-- ─── DARK_MODE ─────────────────────────────────────────────────────────────────
-- Pattern 1 demo: UI feature flag with custom disabled message
-- Scenario: Dark mode theme in development — not ready for users
INSERT INTO feature_flags (name, description, enabled, rollout_percentage, environment)
VALUES (
    'DARK_MODE',
    'Dark mode UI theme. Currently in internal beta. Enable for production rollout in next sprint.',
    false,
    100,
    'dev'
);

-- ─── MAINTENANCE_MODE ──────────────────────────────────────────────────────────
-- Kill switch example: Disable all write operations during maintenance
-- Scenario: Database migration window — read-only mode
INSERT INTO feature_flags (name, description, enabled, rollout_percentage, environment)
VALUES (
    'MAINTENANCE_MODE',
    'KILL SWITCH: Disables all write operations during maintenance windows. Enable only during planned downtime.',
    false,
    100,
    'all'
);
