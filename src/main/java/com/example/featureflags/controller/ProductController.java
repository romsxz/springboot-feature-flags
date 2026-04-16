package com.example.featureflags.controller;

import com.example.featureflags.annotation.FeatureToggle;
import com.example.featureflags.dto.ApiResponse;
import com.example.featureflags.service.FeatureFlagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Demo controller that showcases all three feature flag patterns in a realistic
 * e-commerce product context.
 *
 * <h2>Three Feature Flag Patterns Demonstrated</h2>
 *
 * <h3>Pattern 1 – Declarative (AOP) via {@code @FeatureToggle}</h3>
 * <p>The entire endpoint is gated. If the flag is off, the method never executes.
 * Best for "all-or-nothing" feature exposure.
 * <pre>
 *   &#64;GetMapping("/search")
 *   &#64;FeatureToggle("PRODUCT_SEARCH")
 *   public ResponseEntity&lt;?&gt; search(...) { ... }
 * </pre>
 *
 * <h3>Pattern 2 – Programmatic (inline check)</h3>
 * <p>Logic branches inside the method. The endpoint always responds, but the
 * implementation differs based on the flag state. Best for "new algorithm vs old".
 * <pre>
 *   if (featureFlagService.isEnabled("NEW_PRICING")) {
 *       // use new pricing engine
 *   } else {
 *       // use legacy pricing
 *   }
 * </pre>
 *
 * <h3>Pattern 3 – User-targeted (percentage rollout)</h3>
 * <p>Different users see different behaviour. Core to canary releases and A/B tests.
 * <pre>
 *   if (featureFlagService.isEnabledForUser("BETA_CHECKOUT", userId)) {
 *       // return beta checkout
 *   } else {
 *       // return standard checkout
 *   }
 * </pre>
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Product API (Feature Flag Demo)",
     description = """
         Realistic e-commerce product endpoints demonstrating all three feature flag patterns.
         
         | Endpoint | Flag | Pattern |
         |----------|------|---------|
         | GET /products | — | Always available (baseline) |
         | GET /products/search | PRODUCT_SEARCH | Pattern 1: Declarative @FeatureToggle |
         | GET /products/{id}/recommendations | PRODUCT_RECOMMENDATIONS | Pattern 1: Declarative @FeatureToggle |
         | GET /products/{id}/pricing | NEW_PRICING | Pattern 2: Programmatic inline check |
         | POST /products/checkout | BETA_CHECKOUT | Pattern 3: User-targeted (% rollout) |
         | GET /products/dark-mode-preview | DARK_MODE | Pattern 1: @FeatureToggle with custom message |
         
         **How to test:** Use GET /api/v1/flags to see which flags are enabled, then toggle
         them via PATCH /api/v1/flags/{id}/toggle and observe the behaviour change here.
         """)
public class ProductController {

    private final FeatureFlagService featureFlagService;

    // ─── Sample data (replaces a real database for this demo) ───────────────────

    private static final List<Product> PRODUCTS = List.of(
            Product.builder().id(1L).name("Wireless Headphones").category("Electronics")
                    .basePrice(new BigDecimal("99.99")).description("Premium noise-cancelling headphones").build(),
            Product.builder().id(2L).name("Running Shoes").category("Sports")
                    .basePrice(new BigDecimal("79.99")).description("Lightweight carbon-fiber running shoes").build(),
            Product.builder().id(3L).name("Coffee Maker").category("Kitchen")
                    .basePrice(new BigDecimal("49.99")).description("Programmable drip coffee maker").build(),
            Product.builder().id(4L).name("Yoga Mat").category("Sports")
                    .basePrice(new BigDecimal("29.99")).description("Non-slip premium yoga mat").build(),
            Product.builder().id(5L).name("Smart Watch").category("Electronics")
                    .basePrice(new BigDecimal("199.99")).description("Health monitoring smartwatch").build()
    );

    // ─────────────────────────────────────────────────────────────────────────────
    // PATTERN 0: Always available (baseline – no flag guard)
    // ─────────────────────────────────────────────────────────────────────────────

    @GetMapping
    @Operation(
        summary = "List all products",
        description = "Always available. No feature flag guard. This is the baseline endpoint."
    )
    public ResponseEntity<ApiResponse<List<Product>>> getAllProducts() {
        return ResponseEntity.ok(ApiResponse.success(PRODUCTS,
                "Retrieved " + PRODUCTS.size() + " products"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID", description = "Always available. No feature flag guard.")
    public ResponseEntity<ApiResponse<Product>> getProductById(
            @PathVariable @Parameter(description = "Product ID", example = "1") Long id) {
        return PRODUCTS.stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .map(p -> ResponseEntity.ok(ApiResponse.success(p)))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Product not found", "No product with id: " + id)));
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // PATTERN 1: Declarative @FeatureToggle (AOP intercept)
    // Toggle flag OFF → 503. Toggle ON → 200.
    // ─────────────────────────────────────────────────────────────────────────────

    @GetMapping("/search")
    @FeatureToggle("PRODUCT_SEARCH")
    @Operation(
        summary = "[PATTERN 1] Search products — gated by PRODUCT_SEARCH flag",
        description = """
            Demonstrates **Pattern 1: Declarative @FeatureToggle**.
            
            This endpoint is completely blocked by AOP when `PRODUCT_SEARCH` is disabled.
            The method body never executes — the aspect throws a 503 immediately.
            
            **Scenario:** A new ElasticSearch-powered search is being rolled out.
            During testing, the flag is OFF. Once validated, the team enables it globally.
            
            **Try it:**
            1. Toggle `PRODUCT_SEARCH` OFF → this returns 503
            2. Toggle it ON → this returns results
            """
    )
    public ResponseEntity<ApiResponse<List<Product>>> searchProducts(
            @RequestParam @Parameter(description = "Search term", example = "headphones") String query) {
        List<Product> results = PRODUCTS.stream()
                .filter(p -> p.getName().toLowerCase().contains(query.toLowerCase())
                          || p.getCategory().toLowerCase().contains(query.toLowerCase())
                          || p.getDescription().toLowerCase().contains(query.toLowerCase()))
                .toList();
        return ResponseEntity.ok(ApiResponse.success(results,
                "Search completed via ElasticSearch engine. Found " + results.size() + " result(s) for: " + query));
    }

    @GetMapping("/{id}/recommendations")
    @FeatureToggle(value = "PRODUCT_RECOMMENDATIONS",
                   disabledMessage = "AI-powered recommendations are not yet available in your region")
    @Operation(
        summary = "[PATTERN 1] Get AI recommendations — gated by PRODUCT_RECOMMENDATIONS flag",
        description = """
            Demonstrates **Pattern 1: @FeatureToggle with a custom disabled message**.
            
            When the flag is OFF, callers receive the custom `disabledMessage` instead of the
            default — useful for surfacing user-friendly messages via the API.
            
            **Scenario:** Machine learning recommendation engine in gradual rollout.
            """
    )
    public ResponseEntity<ApiResponse<List<Product>>> getRecommendations(
            @PathVariable @Parameter(description = "Product ID to base recommendations on", example = "1") Long id) {
        List<Product> recommendations = PRODUCTS.stream()
                .filter(p -> !p.getId().equals(id))
                .limit(3)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(recommendations,
                "AI-powered recommendations generated for product " + id));
    }

    @GetMapping("/dark-mode-preview")
    @FeatureToggle(value = "DARK_MODE",
                   disabledMessage = "Dark mode is currently in beta. Stay tuned for its release!")
    @Operation(
        summary = "[PATTERN 1] Dark mode preview — gated by DARK_MODE flag",
        description = "Demonstrates how UI feature flags work. Returns dark-mode themed product data."
    )
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDarkModePreview() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of(
                        "theme", "dark",
                        "backgroundColor", "#1a1a2e",
                        "textColor", "#e0e0e0",
                        "accentColor", "#7c4dff",
                        "products", PRODUCTS
                ),
                "Dark mode preview rendered successfully"));
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // PATTERN 2: Programmatic inline check
    // The endpoint always responds; logic branches on flag state.
    // ─────────────────────────────────────────────────────────────────────────────

    @GetMapping("/{id}/pricing")
    @Operation(
        summary = "[PATTERN 2] Get product pricing — branches on NEW_PRICING flag",
        description = """
            Demonstrates **Pattern 2: Programmatic inline feature flag check**.
            
            The endpoint is always available. When `NEW_PRICING` is enabled, a dynamic
            pricing algorithm (surge/discount) is applied. When disabled, the base price
            is returned unchanged.
            
            **Why this pattern?** When you need fallback behaviour rather than a 503.
            The old algorithm remains fully functional while the new one is validated.
            
            **Try it:**
            1. Toggle `NEW_PRICING` OFF → returns base price
            2. Toggle it ON → returns dynamically adjusted price with explanation
            """
    )
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProductPricing(
            @PathVariable @Parameter(description = "Product ID", example = "1") Long id) {
        Product product = PRODUCTS.stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElse(null);

        if (product == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Product not found", "No product with id: " + id));
        }

        if (featureFlagService.isEnabled("NEW_PRICING")) {
            // New dynamic pricing algorithm
            BigDecimal dynamicPrice = product.getBasePrice().multiply(new BigDecimal("0.85"));
            return ResponseEntity.ok(ApiResponse.success(
                    Map.of(
                            "productId", product.getId(),
                            "productName", product.getName(),
                            "originalPrice", product.getBasePrice(),
                            "finalPrice", dynamicPrice,
                            "discount", "15%",
                            "pricingEngine", "NEW_DYNAMIC_PRICING_v2",
                            "message", "Limited time promotional pricing applied"
                    ),
                    "Price calculated using new dynamic pricing engine"));
        } else {
            // Legacy pricing
            return ResponseEntity.ok(ApiResponse.success(
                    Map.of(
                            "productId", product.getId(),
                            "productName", product.getName(),
                            "originalPrice", product.getBasePrice(),
                            "finalPrice", product.getBasePrice(),
                            "pricingEngine", "LEGACY_PRICING_v1",
                            "message", "Standard pricing applied"
                    ),
                    "Price calculated using standard pricing engine"));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // PATTERN 3: User-targeted percentage rollout
    // Different users see different experiences.
    // ─────────────────────────────────────────────────────────────────────────────

    @PostMapping("/checkout")
    @Operation(
        summary = "[PATTERN 3] Checkout — user-targeted BETA_CHECKOUT rollout",
        description = """
            Demonstrates **Pattern 3: User-targeted canary rollout**.
            
            The `BETA_CHECKOUT` flag has a `rolloutPercentage` (default: 50%).
            Using consistent hashing on `userId`, approximately 50% of users receive
            the new checkout flow while the other 50% use the original.
            
            The **same userId always gets the same experience** — no flipping between
            calls. This is critical for UX consistency in A/B tests.
            
            **Try it with different userIds:**
            - `user-001` through `user-010` — observe who gets beta vs. standard
            - Adjust rolloutPercentage via PUT /api/v1/flags/{id} and re-test
            """
    )
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkout(
            @RequestParam @Parameter(description = "User ID for consistent bucket assignment", example = "user-abc-123") String userId,
            @RequestParam @Parameter(description = "Product ID to checkout", example = "1") Long productId) {
        Product product = PRODUCTS.stream()
                .filter(p -> p.getId().equals(productId))
                .findFirst()
                .orElse(null);

        if (product == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Product not found", "No product with id: " + productId));
        }

        boolean betaEnabled = featureFlagService.isEnabledForUser("BETA_CHECKOUT", userId);

        if (betaEnabled) {
            return ResponseEntity.ok(ApiResponse.success(
                    Map.of(
                            "userId", userId,
                            "product", product,
                            "checkoutFlow", "BETA_CHECKOUT_v2",
                            "features", List.of("One-click purchase", "Saved payment methods",
                                                "Express shipping pre-selected", "Real-time inventory check"),
                            "checkoutUrl", "/checkout/beta?user=" + userId,
                            "experience", "BETA"
                    ),
                    "Beta checkout experience activated for user " + userId));
        } else {
            return ResponseEntity.ok(ApiResponse.success(
                    Map.of(
                            "userId", userId,
                            "product", product,
                            "checkoutFlow", "STANDARD_CHECKOUT_v1",
                            "features", List.of("Standard 3-step checkout", "Manual address entry"),
                            "checkoutUrl", "/checkout/standard?user=" + userId,
                            "experience", "STANDARD"
                    ),
                    "Standard checkout experience for user " + userId));
        }
    }

    // ─── Inner DTO ───────────────────────────────────────────────────────────────

    @Data
    @Builder
    public static class Product {
        private Long id;
        private String name;
        private String description;
        private String category;
        private BigDecimal basePrice;
    }
}
