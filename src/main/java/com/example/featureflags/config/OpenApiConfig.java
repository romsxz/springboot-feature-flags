package com.example.featureflags.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger UI configuration.
 *
 * <p>Access Swagger UI at: <a href="http://localhost:8080/swagger-ui.html">http://localhost:8080/swagger-ui.html</a>
 * <p>Raw OpenAPI JSON at:  <a href="http://localhost:8080/api-docs">http://localhost:8080/api-docs</a>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI featureFlagsOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Feature Flags API")
                        .description("""
                                ## Spring Boot Feature Flags — Industry-Standard Implementation
                                
                                Feature flags (feature toggles) allow teams to **enable or disable features dynamically**
                                at runtime without redeployment. This API demonstrates:
                                
                                - **Simple Boolean Toggles** – on/off switches for any feature
                                - **Percentage-Based Rollouts** – gradually roll out to a % of users (canary releases)
                                - **AOP-Driven Guards** – declarative `@FeatureToggle` annotation on controller methods
                                - **Programmatic Checks** – inline `featureFlagService.isEnabled("FLAG_NAME")`
                                - **Kill Switches** – instantly disable a broken feature in production
                                
                                ### API Groups
                                | Group | Path | Purpose |
                                |-------|------|---------|
                                | Feature Flag Management | `/api/v1/flags/**` | CRUD + toggle operations |
                                | Product Demo (Feature-Gated) | `/api/v1/products/**` | Real-world feature flag usage |
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Feature Flags Demo")
                                .email("demo@example.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development Server")
                ));
    }
}
