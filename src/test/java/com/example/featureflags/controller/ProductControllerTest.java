package com.example.featureflags.controller;

import com.example.featureflags.service.FeatureFlagService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for {@link ProductController} verifying all three feature flag patterns.
 *
 * <p>Uses {@code @SpringBootTest} (full application context) rather than {@code @WebMvcTest}
 * because AOP auto-configuration ({@code @EnableAspectJAutoProxy}) is required to proxy
 * the {@code @FeatureToggle} annotation. Web-layer slice tests do not load AOP infrastructure.
 *
 * <p>{@code @MockBean} replaces the real {@link FeatureFlagService} so flag state is
 * controlled per test, while the {@code FeatureFlagAspect} bean remains fully active.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("ProductController Feature Flag Integration Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FeatureFlagService featureFlagService;

    // ─────────────────────── Baseline (no flag guard) ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/products – always available")
    class GetAllProductsTests {

        @Test
        @DisplayName("returns 200 with product list (no flag needed)")
        void returnsProductsWithoutFlag() throws Exception {
            mockMvc.perform(get("/api/v1/products"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products/{id} – always available")
    class GetProductByIdTests {

        @Test
        @DisplayName("returns 200 for valid product id")
        void returnsProduct() throws Exception {
            mockMvc.perform(get("/api/v1/products/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.name").value("Wireless Headphones"));
        }

        @Test
        @DisplayName("returns 404 for non-existent product id")
        void returns404ForMissingProduct() throws Exception {
            mockMvc.perform(get("/api/v1/products/999"))
                    .andExpect(status().isNotFound());
        }
    }

    // ─────────────────────── PATTERN 1: @FeatureToggle (AOP) ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/products/search – Pattern 1: @FeatureToggle(PRODUCT_SEARCH)")
    class ProductSearchFeatureFlagTests {

        @Test
        @DisplayName("returns 200 with results when PRODUCT_SEARCH flag is ENABLED")
        void allowsSearchWhenFlagEnabled() throws Exception {
            given(featureFlagService.isEnabled("PRODUCT_SEARCH")).willReturn(true);

            mockMvc.perform(get("/api/v1/products/search").param("query", "headphones"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray());
        }

        @Test
        @DisplayName("returns 503 when PRODUCT_SEARCH flag is DISABLED (AOP kill switch)")
        void blocks503WhenFlagDisabled() throws Exception {
            // The aspect calls isEnabled() and throws FeatureDisabledException when false
            given(featureFlagService.isEnabled("PRODUCT_SEARCH")).willReturn(false);

            mockMvc.perform(get("/api/v1/products/search").param("query", "headphones"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("returns empty results for search term with no matches")
        void returnsEmptyResultsForNoMatch() throws Exception {
            given(featureFlagService.isEnabled("PRODUCT_SEARCH")).willReturn(true);

            mockMvc.perform(get("/api/v1/products/search").param("query", "zxqwerty12345"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products/{id}/recommendations – Pattern 1: @FeatureToggle(PRODUCT_RECOMMENDATIONS)")
    class ProductRecommendationsFeatureFlagTests {

        @Test
        @DisplayName("returns 200 with recommendations when flag is ENABLED")
        void returnsRecommendationsWhenEnabled() throws Exception {
            given(featureFlagService.isEnabled("PRODUCT_RECOMMENDATIONS")).willReturn(true);

            mockMvc.perform(get("/api/v1/products/1/recommendations"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());
        }

        @Test
        @DisplayName("returns 503 with custom message when PRODUCT_RECOMMENDATIONS is DISABLED")
        void returns503WithCustomMessageWhenDisabled() throws Exception {
            // The aspect calls isEnabled() and throws FeatureDisabledException when false
            given(featureFlagService.isEnabled("PRODUCT_RECOMMENDATIONS")).willReturn(false);

            mockMvc.perform(get("/api/v1/products/1/recommendations"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/products/dark-mode-preview – Pattern 1: @FeatureToggle(DARK_MODE)")
    class DarkModeFeatureFlagTests {

        @Test
        @DisplayName("returns 200 with dark mode data when flag is ENABLED")
        void returnsDarkModeDataWhenEnabled() throws Exception {
            given(featureFlagService.isEnabled("DARK_MODE")).willReturn(true);

            mockMvc.perform(get("/api/v1/products/dark-mode-preview"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.theme").value("dark"));
        }

        @Test
        @DisplayName("returns 503 when DARK_MODE flag is DISABLED")
        void returns503WhenDisabled() throws Exception {
            // The aspect calls isEnabled() and throws FeatureDisabledException when false
            given(featureFlagService.isEnabled("DARK_MODE")).willReturn(false);

            mockMvc.perform(get("/api/v1/products/dark-mode-preview"))
                    .andExpect(status().isServiceUnavailable());
        }
    }

    // ─────────────────────── PATTERN 2: Programmatic inline check ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/products/{id}/pricing – Pattern 2: Programmatic NEW_PRICING check")
    class ProductPricingFeatureFlagTests {

        @Test
        @DisplayName("returns new dynamic pricing when NEW_PRICING flag is ENABLED")
        void returnsNewPricingWhenFlagEnabled() throws Exception {
            given(featureFlagService.isEnabled("NEW_PRICING")).willReturn(true);

            mockMvc.perform(get("/api/v1/products/1/pricing"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.pricingEngine").value("NEW_DYNAMIC_PRICING_v2"))
                    .andExpect(jsonPath("$.data.discount").value("15%"));
        }

        @Test
        @DisplayName("returns legacy pricing when NEW_PRICING flag is DISABLED (graceful degradation)")
        void returnsLegacyPricingWhenFlagDisabled() throws Exception {
            given(featureFlagService.isEnabled("NEW_PRICING")).willReturn(false);

            mockMvc.perform(get("/api/v1/products/1/pricing"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.pricingEngine").value("LEGACY_PRICING_v1"));
        }

        @Test
        @DisplayName("returns 404 for non-existent product in pricing endpoint")
        void returns404ForMissingProduct() throws Exception {
            given(featureFlagService.isEnabled("NEW_PRICING")).willReturn(true);

            mockMvc.perform(get("/api/v1/products/999/pricing"))
                    .andExpect(status().isNotFound());
        }
    }

    // ─────────────────────── PATTERN 3: User-targeted rollout ───────────────────────

    @Nested
    @DisplayName("POST /api/v1/products/checkout – Pattern 3: User-targeted BETA_CHECKOUT")
    class CheckoutFeatureFlagTests {

        @Test
        @DisplayName("returns beta checkout experience when user IS in rollout")
        void returnsBetaCheckoutForUserInRollout() throws Exception {
            given(featureFlagService.isEnabledForUser("BETA_CHECKOUT", "user-beta-123")).willReturn(true);

            mockMvc.perform(post("/api/v1/products/checkout")
                            .param("userId", "user-beta-123")
                            .param("productId", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.experience").value("BETA"))
                    .andExpect(jsonPath("$.data.checkoutFlow").value("BETA_CHECKOUT_v2"));
        }

        @Test
        @DisplayName("returns standard checkout experience when user is NOT in rollout")
        void returnsStandardCheckoutForUserOutsideRollout() throws Exception {
            given(featureFlagService.isEnabledForUser("BETA_CHECKOUT", "user-standard-456")).willReturn(false);

            mockMvc.perform(post("/api/v1/products/checkout")
                            .param("userId", "user-standard-456")
                            .param("productId", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.experience").value("STANDARD"))
                    .andExpect(jsonPath("$.data.checkoutFlow").value("STANDARD_CHECKOUT_v1"));
        }

        @Test
        @DisplayName("returns 404 when product for checkout does not exist")
        void returns404ForMissingProductInCheckout() throws Exception {
            given(featureFlagService.isEnabledForUser("BETA_CHECKOUT", "user-123")).willReturn(true);

            mockMvc.perform(post("/api/v1/products/checkout")
                            .param("userId", "user-123")
                            .param("productId", "999"))
                    .andExpect(status().isNotFound());
        }
    }
}
