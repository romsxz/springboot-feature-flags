package com.example.featureflags.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative feature flag guard for controller methods (or any Spring-managed bean).
 *
 * <h3>Purpose</h3>
 * <p>Annotating a method with {@code @FeatureToggle("FLAG_NAME")} causes the AOP aspect
 * ({@link com.example.featureflags.aspect.FeatureFlagAspect}) to intercept the call and
 * verify the named flag is enabled <em>before</em> the method body executes.
 *
 * <p>If the flag is disabled, a {@link com.example.featureflags.exception.FeatureDisabledException}
 * is thrown and the method is never invoked. The global exception handler translates this
 * into an HTTP 503 response with a meaningful message.
 *
 * <h3>When to use declarative vs programmatic</h3>
 * <table border="1">
 *   <tr><th>Approach</th><th>Best For</th></tr>
 *   <tr><td>{@code @FeatureToggle}</td><td>Entire endpoint is behind a flag (all-or-nothing)</td></tr>
 *   <tr><td>{@code featureFlagService.isEnabled()}</td><td>Branching logic inside a method (e.g., new algorithm vs. old)</td></tr>
 *   <tr><td>{@code featureFlagService.isEnabledForUser()}</td><td>Per-user targeting / canary rollouts</td></tr>
 * </table>
 *
 * <h3>Usage example</h3>
 * <pre>{@code
 * @GetMapping("/search")
 * @FeatureToggle("PRODUCT_SEARCH")
 * public ResponseEntity<List<Product>> search(@RequestParam String query) {
 *     return ResponseEntity.ok(productService.search(query));
 * }
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FeatureToggle {

    /**
     * The SCREAMING_SNAKE_CASE name of the feature flag to evaluate.
     */
    String value();

    /**
     * Optional custom message returned to the caller when the feature is disabled.
     */
    String disabledMessage() default "";
}
