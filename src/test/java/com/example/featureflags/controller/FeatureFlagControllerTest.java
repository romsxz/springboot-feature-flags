package com.example.featureflags.controller;

import com.example.featureflags.dto.FeatureFlagRequest;
import com.example.featureflags.dto.FeatureFlagResponse;
import com.example.featureflags.exception.DuplicateFlagNameException;
import com.example.featureflags.exception.FeatureFlagNotFoundException;
import com.example.featureflags.service.FeatureFlagService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web layer (slice) tests for {@link FeatureFlagController}.
 *
 * <p>{@code @WebMvcTest} loads only the web layer (controllers, filters, exception handlers)
 * without a full Spring context. The service is mocked with {@code @MockBean}.
 * This keeps tests fast and focused on HTTP behaviour.
 */
@WebMvcTest(FeatureFlagController.class)
@DisplayName("FeatureFlagController Web Layer Tests")
class FeatureFlagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FeatureFlagService featureFlagService;

    private FeatureFlagResponse enabledFlagResponse;
    private FeatureFlagResponse disabledFlagResponse;

    @BeforeEach
    void setUp() {
        enabledFlagResponse = FeatureFlagResponse.builder()
                .id(1L)
                .name("PRODUCT_SEARCH")
                .description("Product search feature")
                .enabled(true)
                .rolloutPercentage(100)
                .environment("all")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        disabledFlagResponse = FeatureFlagResponse.builder()
                .id(2L)
                .name("DARK_MODE")
                .description("Dark mode feature")
                .enabled(false)
                .rolloutPercentage(100)
                .environment("dev")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ─────────────────────── GET ALL FLAGS ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/flags")
    class GetAllFlagsTests {

        @Test
        @DisplayName("returns 200 with list of all flags")
        void returnsAllFlags() throws Exception {
            given(featureFlagService.getAllFlags()).willReturn(List.of(enabledFlagResponse, disabledFlagResponse));

            mockMvc.perform(get("/api/v1/flags"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data", hasSize(2)))
                    .andExpect(jsonPath("$.data[0].name").value("PRODUCT_SEARCH"))
                    .andExpect(jsonPath("$.data[1].name").value("DARK_MODE"));
        }

        @Test
        @DisplayName("returns 200 with empty list when no flags exist")
        void returnsEmptyList() throws Exception {
            given(featureFlagService.getAllFlags()).willReturn(List.of());

            mockMvc.perform(get("/api/v1/flags"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data", hasSize(0)));
        }
    }

    // ─────────────────────── GET ENABLED FLAGS ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/flags/enabled")
    class GetEnabledFlagsTests {

        @Test
        @DisplayName("returns only enabled flags")
        void returnsEnabledFlags() throws Exception {
            given(featureFlagService.getEnabledFlags()).willReturn(List.of(enabledFlagResponse));

            mockMvc.perform(get("/api/v1/flags/enabled"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data", hasSize(1)))
                    .andExpect(jsonPath("$.data[0].enabled").value(true));
        }
    }

    // ─────────────────────── GET BY ID ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/flags/{id}")
    class GetByIdTests {

        @Test
        @DisplayName("returns 200 with flag when found")
        void returnsFlagById() throws Exception {
            given(featureFlagService.getFlagById(1L)).willReturn(enabledFlagResponse);

            mockMvc.perform(get("/api/v1/flags/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.name").value("PRODUCT_SEARCH"))
                    .andExpect(jsonPath("$.data.enabled").value(true));
        }

        @Test
        @DisplayName("returns 404 when flag not found")
        void returns404WhenNotFound() throws Exception {
            given(featureFlagService.getFlagById(99L))
                    .willThrow(new FeatureFlagNotFoundException("Feature flag not found with id: 99"));

            mockMvc.perform(get("/api/v1/flags/99"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    // ─────────────────────── GET BY NAME ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/flags/name/{name}")
    class GetByNameTests {

        @Test
        @DisplayName("returns 200 with flag when found by name")
        void returnsFlagByName() throws Exception {
            given(featureFlagService.getFlagByName("PRODUCT_SEARCH")).willReturn(enabledFlagResponse);

            mockMvc.perform(get("/api/v1/flags/name/PRODUCT_SEARCH"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.name").value("PRODUCT_SEARCH"));
        }
    }

    // ─────────────────────── CHECK FLAG ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/flags/{name}/check")
    class CheckFlagTests {

        @Test
        @DisplayName("returns enabled=true when flag is enabled")
        void returnsEnabledTrue() throws Exception {
            given(featureFlagService.isEnabled("PRODUCT_SEARCH")).willReturn(true);

            mockMvc.perform(get("/api/v1/flags/PRODUCT_SEARCH/check"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.enabled").value(true))
                    .andExpect(jsonPath("$.data.flagName").value("PRODUCT_SEARCH"));
        }

        @Test
        @DisplayName("returns enabled=false when flag is disabled")
        void returnsEnabledFalse() throws Exception {
            given(featureFlagService.isEnabled("DARK_MODE")).willReturn(false);

            mockMvc.perform(get("/api/v1/flags/DARK_MODE/check"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.enabled").value(false));
        }
    }

    // ─────────────────────── CHECK FOR USER ───────────────────────

    @Nested
    @DisplayName("GET /api/v1/flags/{name}/check/user/{userId}")
    class CheckFlagForUserTests {

        @Test
        @DisplayName("returns enabled=true for user in rollout")
        void returnsEnabledForUserInRollout() throws Exception {
            given(featureFlagService.isEnabledForUser("BETA_CHECKOUT", "user-123")).willReturn(true);

            mockMvc.perform(get("/api/v1/flags/BETA_CHECKOUT/check/user/user-123"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.enabled").value(true))
                    .andExpect(jsonPath("$.data.userId").value("user-123"));
        }

        @Test
        @DisplayName("returns enabled=false for user outside rollout")
        void returnsDisabledForUserOutsideRollout() throws Exception {
            given(featureFlagService.isEnabledForUser("BETA_CHECKOUT", "user-999")).willReturn(false);

            mockMvc.perform(get("/api/v1/flags/BETA_CHECKOUT/check/user/user-999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.enabled").value(false));
        }
    }

    // ─────────────────────── CREATE FLAG ───────────────────────

    @Nested
    @DisplayName("POST /api/v1/flags")
    class CreateFlagTests {

        @Test
        @DisplayName("returns 201 when flag is created successfully")
        void createsFlag() throws Exception {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("NEW_FEATURE")
                    .description("A new feature")
                    .enabled(true)
                    .rolloutPercentage(100)
                    .environment("all")
                    .build();

            given(featureFlagService.createFlag(any(FeatureFlagRequest.class))).willReturn(
                    FeatureFlagResponse.builder()
                            .id(5L).name("NEW_FEATURE").description("A new feature")
                            .enabled(true).rolloutPercentage(100).environment("all").build());

            mockMvc.perform(post("/api/v1/flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.name").value("NEW_FEATURE"))
                    .andExpect(jsonPath("$.data.id").value(5));
        }

        @Test
        @DisplayName("returns 400 when flag name is blank")
        void returns400WhenNameBlank() throws Exception {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("")
                    .description("test")
                    .enabled(true)
                    .rolloutPercentage(100)
                    .environment("all")
                    .build();

            mockMvc.perform(post("/api/v1/flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("returns 400 when name is not SCREAMING_SNAKE_CASE")
        void returns400WhenNameInvalidFormat() throws Exception {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("invalid-flag-name")
                    .description("test")
                    .enabled(true)
                    .rolloutPercentage(100)
                    .environment("all")
                    .build();

            mockMvc.perform(post("/api/v1/flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when rollout percentage is out of range")
        void returns400WhenRolloutInvalid() throws Exception {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("VALID_NAME")
                    .description("test")
                    .enabled(true)
                    .rolloutPercentage(150)
                    .environment("all")
                    .build();

            mockMvc.perform(post("/api/v1/flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 409 when flag name already exists")
        void returns409OnDuplicateName() throws Exception {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("PRODUCT_SEARCH")
                    .description("duplicate")
                    .enabled(true)
                    .rolloutPercentage(100)
                    .environment("all")
                    .build();

            given(featureFlagService.createFlag(any()))
                    .willThrow(new DuplicateFlagNameException("Flag name PRODUCT_SEARCH already exists"));

            mockMvc.perform(post("/api/v1/flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    // ─────────────────────── TOGGLE FLAG ───────────────────────

    @Nested
    @DisplayName("PATCH /api/v1/flags/{id}/toggle")
    class ToggleFlagTests {

        @Test
        @DisplayName("returns 200 with updated flag after toggle")
        void togglingReturnsUpdatedFlag() throws Exception {
            FeatureFlagResponse toggled = FeatureFlagResponse.builder()
                    .id(1L).name("PRODUCT_SEARCH").enabled(false).rolloutPercentage(100).environment("all").build();

            given(featureFlagService.toggleFlag(1L)).willReturn(toggled);

            mockMvc.perform(patch("/api/v1/flags/1/toggle"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.enabled").value(false))
                    .andExpect(jsonPath("$.message").value(containsString("DISABLED")));
        }
    }

    // ─────────────────────── DELETE FLAG ───────────────────────

    @Nested
    @DisplayName("DELETE /api/v1/flags/{id}")
    class DeleteFlagTests {

        @Test
        @DisplayName("returns 200 on successful deletion")
        void deletesFlag() throws Exception {
            willDoNothing().given(featureFlagService).deleteFlag(1L);

            mockMvc.perform(delete("/api/v1/flags/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }

        @Test
        @DisplayName("returns 404 when flag to delete not found")
        void returns404WhenDeleteTargetNotFound() throws Exception {
            willThrow(new FeatureFlagNotFoundException("Feature flag not found with id: 99"))
                    .given(featureFlagService).deleteFlag(99L);

            mockMvc.perform(delete("/api/v1/flags/99"))
                    .andExpect(status().isNotFound());
        }
    }

    // ─────────────────────── UPDATE FLAG ───────────────────────

    @Nested
    @DisplayName("PUT /api/v1/flags/{id}")
    class UpdateFlagTests {

        @Test
        @DisplayName("returns 200 with updated flag")
        void updatesFlag() throws Exception {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("PRODUCT_SEARCH")
                    .description("Updated description")
                    .enabled(false)
                    .rolloutPercentage(75)
                    .environment("prod")
                    .build();

            FeatureFlagResponse updated = FeatureFlagResponse.builder()
                    .id(1L).name("PRODUCT_SEARCH").description("Updated description")
                    .enabled(false).rolloutPercentage(75).environment("prod").build();

            given(featureFlagService.updateFlag(eq(1L), any(FeatureFlagRequest.class))).willReturn(updated);

            mockMvc.perform(put("/api/v1/flags/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.rolloutPercentage").value(75))
                    .andExpect(jsonPath("$.data.enabled").value(false));
        }
    }
}
