package com.example.featureflags.service;

import com.example.featureflags.dto.FeatureFlagRequest;
import com.example.featureflags.dto.FeatureFlagResponse;
import com.example.featureflags.entity.FeatureFlag;
import com.example.featureflags.exception.DuplicateFlagNameException;
import com.example.featureflags.exception.FeatureFlagNotFoundException;
import com.example.featureflags.repository.FeatureFlagRepository;
import com.example.featureflags.service.impl.FeatureFlagServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

/**
 * Unit tests for {@link FeatureFlagServiceImpl}.
 *
 * <p>Uses Mockito to isolate the service from the repository. No Spring context is loaded
 * (pure JUnit 5 + Mockito), making these tests extremely fast.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("FeatureFlagService Unit Tests")
class FeatureFlagServiceTest {

    @Mock
    private FeatureFlagRepository repository;

    @InjectMocks
    private FeatureFlagServiceImpl service;

    private FeatureFlag enabledFlag;
    private FeatureFlag disabledFlag;
    private FeatureFlag partialRolloutFlag;

    @BeforeEach
    void setUp() {
        enabledFlag = FeatureFlag.builder()
                .id(1L)
                .name("PRODUCT_SEARCH")
                .description("Product search feature")
                .enabled(true)
                .rolloutPercentage(100)
                .environment("all")
                .build();

        disabledFlag = FeatureFlag.builder()
                .id(2L)
                .name("DARK_MODE")
                .description("Dark mode feature")
                .enabled(false)
                .rolloutPercentage(100)
                .environment("dev")
                .build();

        partialRolloutFlag = FeatureFlag.builder()
                .id(3L)
                .name("BETA_CHECKOUT")
                .description("Beta checkout 50% rollout")
                .enabled(true)
                .rolloutPercentage(50)
                .environment("prod")
                .build();
    }

    // ─────────────────────── isEnabled() ───────────────────────

    @Nested
    @DisplayName("isEnabled() – simple boolean evaluation")
    class IsEnabledTests {

        @Test
        @DisplayName("returns true when flag exists, is enabled, and rollout = 100%")
        void returnsTrueWhenFlagEnabledAndFullRollout() {
            given(repository.findByName("PRODUCT_SEARCH")).willReturn(Optional.of(enabledFlag));

            assertThat(service.isEnabled("PRODUCT_SEARCH")).isTrue();
        }

        @Test
        @DisplayName("returns false when flag is disabled")
        void returnsFalseWhenFlagDisabled() {
            given(repository.findByName("DARK_MODE")).willReturn(Optional.of(disabledFlag));

            assertThat(service.isEnabled("DARK_MODE")).isFalse();
        }

        @Test
        @DisplayName("returns false when rollout percentage < 100 (use isEnabledForUser instead)")
        void returnsFalseWhenPartialRollout() {
            given(repository.findByName("BETA_CHECKOUT")).willReturn(Optional.of(partialRolloutFlag));

            assertThat(service.isEnabled("BETA_CHECKOUT")).isFalse();
        }

        @Test
        @DisplayName("returns false (fail-safe) when flag does not exist")
        void returnsFalseWhenFlagNotFound() {
            given(repository.findByName("UNKNOWN_FLAG")).willReturn(Optional.empty());

            assertThat(service.isEnabled("UNKNOWN_FLAG")).isFalse();
        }
    }

    // ─────────────────────── isEnabledForUser() ───────────────────────

    @Nested
    @DisplayName("isEnabledForUser() – percentage rollout evaluation")
    class IsEnabledForUserTests {

        @Test
        @DisplayName("returns true for 100% rollout regardless of userId")
        void returnsTrueForFullRollout() {
            given(repository.findByName("PRODUCT_SEARCH")).willReturn(Optional.of(enabledFlag));

            assertThat(service.isEnabledForUser("PRODUCT_SEARCH", "any-user-id")).isTrue();
        }

        @Test
        @DisplayName("returns false when flag is globally disabled, even with userId")
        void returnsFalseWhenGloballyDisabled() {
            given(repository.findByName("DARK_MODE")).willReturn(Optional.of(disabledFlag));

            assertThat(service.isEnabledForUser("DARK_MODE", "user-123")).isFalse();
        }

        @Test
        @DisplayName("produces consistent assignment – same user always gets same result")
        void isConsistentForSameUser() {
            given(repository.findByName("BETA_CHECKOUT")).willReturn(Optional.of(partialRolloutFlag));

            boolean firstCall = service.isEnabledForUser("BETA_CHECKOUT", "user-stable-123");
            boolean secondCall = service.isEnabledForUser("BETA_CHECKOUT", "user-stable-123");

            assertThat(firstCall).isEqualTo(secondCall);
        }

        @Test
        @DisplayName("0% rollout disables for all users")
        void zeroPercentRolloutDisablesForAllUsers() {
            FeatureFlag zeroRollout = FeatureFlag.builder()
                    .id(4L).name("ZERO_FLAG").enabled(true).rolloutPercentage(0).build();
            given(repository.findByName("ZERO_FLAG")).willReturn(Optional.of(zeroRollout));

            assertThat(service.isEnabledForUser("ZERO_FLAG", "user-1")).isFalse();
            assertThat(service.isEnabledForUser("ZERO_FLAG", "user-2")).isFalse();
            assertThat(service.isEnabledForUser("ZERO_FLAG", "user-3")).isFalse();
        }
    }

    // ─────────────────────── CRUD ───────────────────────

    @Nested
    @DisplayName("getAllFlags()")
    class GetAllFlagsTests {

        @Test
        @DisplayName("returns mapped responses for all flags")
        void returnsAllFlags() {
            given(repository.findAll()).willReturn(List.of(enabledFlag, disabledFlag));

            List<FeatureFlagResponse> result = service.getAllFlags();

            assertThat(result).hasSize(2);
            assertThat(result).extracting(FeatureFlagResponse::getName)
                    .containsExactlyInAnyOrder("PRODUCT_SEARCH", "DARK_MODE");
        }

        @Test
        @DisplayName("returns empty list when no flags exist")
        void returnsEmptyListWhenNoFlags() {
            given(repository.findAll()).willReturn(List.of());

            assertThat(service.getAllFlags()).isEmpty();
        }
    }

    @Nested
    @DisplayName("getFlagById()")
    class GetFlagByIdTests {

        @Test
        @DisplayName("returns flag response when found")
        void returnsFlagWhenFound() {
            given(repository.findById(1L)).willReturn(Optional.of(enabledFlag));

            FeatureFlagResponse result = service.getFlagById(1L);

            assertThat(result.getName()).isEqualTo("PRODUCT_SEARCH");
            assertThat(result.isEnabled()).isTrue();
        }

        @Test
        @DisplayName("throws FeatureFlagNotFoundException when not found")
        void throwsWhenNotFound() {
            given(repository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.getFlagById(99L))
                    .isInstanceOf(FeatureFlagNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    @Nested
    @DisplayName("getFlagByName()")
    class GetFlagByNameTests {

        @Test
        @DisplayName("returns flag response when found by name")
        void returnsFlagByName() {
            given(repository.findByName("PRODUCT_SEARCH")).willReturn(Optional.of(enabledFlag));

            FeatureFlagResponse result = service.getFlagByName("PRODUCT_SEARCH");

            assertThat(result.getName()).isEqualTo("PRODUCT_SEARCH");
        }

        @Test
        @DisplayName("throws FeatureFlagNotFoundException when name not found")
        void throwsWhenNameNotFound() {
            given(repository.findByName("NONEXISTENT")).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.getFlagByName("NONEXISTENT"))
                    .isInstanceOf(FeatureFlagNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("createFlag()")
    class CreateFlagTests {

        @Test
        @DisplayName("creates and returns new flag when name is unique")
        void createsFlag() {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("NEW_FEATURE")
                    .description("A brand new feature")
                    .enabled(true)
                    .rolloutPercentage(100)
                    .environment("all")
                    .build();

            FeatureFlag saved = FeatureFlag.builder()
                    .id(10L).name("NEW_FEATURE").description("A brand new feature")
                    .enabled(true).rolloutPercentage(100).environment("all").build();

            given(repository.existsByName("NEW_FEATURE")).willReturn(false);
            given(repository.save(any(FeatureFlag.class))).willReturn(saved);

            FeatureFlagResponse result = service.createFlag(request);

            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getName()).isEqualTo("NEW_FEATURE");
            assertThat(result.isEnabled()).isTrue();
            then(repository).should().save(any(FeatureFlag.class));
        }

        @Test
        @DisplayName("throws DuplicateFlagNameException when name already exists")
        void throwsOnDuplicateName() {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("PRODUCT_SEARCH")
                    .description("Duplicate")
                    .enabled(true)
                    .rolloutPercentage(100)
                    .environment("all")
                    .build();

            given(repository.existsByName("PRODUCT_SEARCH")).willReturn(true);

            assertThatThrownBy(() -> service.createFlag(request))
                    .isInstanceOf(DuplicateFlagNameException.class)
                    .hasMessageContaining("PRODUCT_SEARCH");

            then(repository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("updateFlag()")
    class UpdateFlagTests {

        @Test
        @DisplayName("updates and returns flag")
        void updatesFlag() {
            FeatureFlagRequest request = FeatureFlagRequest.builder()
                    .name("PRODUCT_SEARCH")
                    .description("Updated description")
                    .enabled(false)
                    .rolloutPercentage(75)
                    .environment("prod")
                    .build();

            given(repository.findById(1L)).willReturn(Optional.of(enabledFlag));
            // existsByName is NOT called when the name hasn't changed (short-circuit: !flag.getName().equals(request.getName()))
            given(repository.save(any(FeatureFlag.class))).willAnswer(inv -> inv.getArgument(0));

            FeatureFlagResponse result = service.updateFlag(1L, request);

            assertThat(result.isEnabled()).isFalse();
            assertThat(result.getRolloutPercentage()).isEqualTo(75);
        }

        @Test
        @DisplayName("throws FeatureFlagNotFoundException when flag to update not found")
        void throwsWhenFlagNotFound() {
            given(repository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateFlag(99L, FeatureFlagRequest.builder()
                    .name("X").description("x").enabled(true).rolloutPercentage(100).environment("all").build()))
                    .isInstanceOf(FeatureFlagNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("toggleFlag()")
    class ToggleFlagTests {

        @Test
        @DisplayName("flips enabled flag to disabled")
        void togglesEnabledToDisabled() {
            given(repository.findById(1L)).willReturn(Optional.of(enabledFlag));
            given(repository.save(any(FeatureFlag.class))).willAnswer(inv -> inv.getArgument(0));

            FeatureFlagResponse result = service.toggleFlag(1L);

            assertThat(result.isEnabled()).isFalse();
        }

        @Test
        @DisplayName("flips disabled flag to enabled")
        void togglesDisabledToEnabled() {
            given(repository.findById(2L)).willReturn(Optional.of(disabledFlag));
            given(repository.save(any(FeatureFlag.class))).willAnswer(inv -> inv.getArgument(0));

            FeatureFlagResponse result = service.toggleFlag(2L);

            assertThat(result.isEnabled()).isTrue();
        }
    }

    @Nested
    @DisplayName("deleteFlag()")
    class DeleteFlagTests {

        @Test
        @DisplayName("deletes flag by id without error")
        void deletesFlagById() {
            given(repository.findById(1L)).willReturn(Optional.of(enabledFlag));

            assertThatCode(() -> service.deleteFlag(1L)).doesNotThrowAnyException();
            then(repository).should().delete(enabledFlag);
        }

        @Test
        @DisplayName("throws FeatureFlagNotFoundException when flag to delete not found")
        void throwsWhenFlagToDeleteNotFound() {
            given(repository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteFlag(99L))
                    .isInstanceOf(FeatureFlagNotFoundException.class);
            then(repository).should(never()).delete(any());
        }
    }
}
