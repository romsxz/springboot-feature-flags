package com.example.featureflags.aspect;

import com.example.featureflags.annotation.FeatureToggle;
import com.example.featureflags.exception.FeatureDisabledException;
import com.example.featureflags.service.FeatureFlagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * AOP Aspect that enforces {@link FeatureToggle} guards at the method level.
 *
 * <h3>How it works</h3>
 * <ol>
 *   <li>Spring AOP intercepts any method annotated with {@code @FeatureToggle}.</li>
 *   <li>The aspect reads the flag name from the annotation.</li>
 *   <li>It calls {@link FeatureFlagService#isEnabled(String)} to evaluate the flag.</li>
 *   <li>If <b>enabled</b>: the original method proceeds normally.</li>
 *   <li>If <b>disabled</b>: a {@link FeatureDisabledException} is thrown BEFORE the method
 *       body runs – no side effects, no partial state changes.</li>
 * </ol>
 *
 * <h3>Why AOP?</h3>
 * <p>AOP (Aspect-Oriented Programming) keeps feature flag checks out of business logic.
 * Controllers stay clean and focused. Adding or removing a flag guard is a one-line change
 * to the annotation, not a surgical edit inside method bodies.
 *
 * <h3>Limitation</h3>
 * <p>Spring AOP uses proxies, so {@code @FeatureToggle} only works on public methods of
 * Spring-managed beans. For internal method calls within the same class, use programmatic
 * checks via {@link FeatureFlagService} directly.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FeatureFlagAspect {

    private final FeatureFlagService featureFlagService;

    /**
     * Intercepts any method annotated with {@link FeatureToggle} and evaluates the flag.
     */
    @Around("@annotation(com.example.featureflags.annotation.FeatureToggle)")
    public Object checkFeatureFlag(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        FeatureToggle featureToggle = method.getAnnotation(FeatureToggle.class);
        String flagName = featureToggle.value();

        log.debug("AOP: Evaluating @FeatureToggle [{}] for method [{}]",
                flagName, method.getName());

        boolean enabled = featureFlagService.isEnabled(flagName);

        if (!enabled) {
            String message = featureToggle.disabledMessage().isBlank()
                    ? "Feature [" + flagName + "] is currently disabled"
                    : featureToggle.disabledMessage();

            log.info("AOP: Blocking method [{}] – feature flag [{}] is DISABLED",
                    method.getName(), flagName);
            throw new FeatureDisabledException(flagName, message);
        }

        log.debug("AOP: Allowing method [{}] – feature flag [{}] is ENABLED", method.getName(), flagName);
        return joinPoint.proceed();
    }
}
