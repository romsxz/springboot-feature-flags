package com.example.featureflags;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SpringBoot Feature Flags Demo Application
 *
 * <p>Feature flags (also called feature toggles, feature switches, or feature gates) are a
 * software engineering technique that allows teams to enable or disable functionality at runtime
 * WITHOUT deploying new code. They decouple deployment from release, enabling:
 *
 * <ul>
 *   <li><b>Trunk-based development</b> – merge incomplete features behind a flag
 *   <li><b>Canary releases</b> – roll out to a percentage of users first
 *   <li><b>A/B testing</b> – measure impact of a feature on a subset of users
 *   <li><b>Kill switches</b> – instantly disable a problematic feature in production
 *   <li><b>Operational toggles</b> – degrade gracefully during high load
 * </ul>
 *
 * <p>This application demonstrates the patterns using Spring Boot 3.4, AOP, JPA, and Swagger UI.
 */
@SpringBootApplication
public class FeatureFlagsApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeatureFlagsApplication.class, args);
    }
}
