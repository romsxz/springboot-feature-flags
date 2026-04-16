# Spring Boot Feature Flags

> **Industry-standard Feature Flag implementation** demonstrating dynamic feature toggling, canary releases, A/B testing, and kill switches — built with Spring Boot 3.4, AOP, JPA, and Swagger UI.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Technology Stack](#technology-stack)
3. [What Are Feature Flags?](#what-are-feature-flags)
4. [The Three Patterns Demonstrated](#the-three-patterns-demonstrated)
5. [Project Structure](#project-structure)
6. [Getting Started](#getting-started)
7. [API Workflow](#api-workflow)
8. [Seeded Feature Flags](#seeded-feature-flags)
9. [Advantages & Industry Best Practices Applied](#advantages--industry-best-practices-applied)
10. [Scaling to Production](#scaling-to-production)

---

## Project Overview

This project demonstrates how production-grade Spring Boot applications implement **Feature Flags** (also called feature toggles, feature gates, or feature switches) as a first-class engineering capability.

Feature flags allow teams to:

| Use Case | Description |
|----------|-------------|
| **Trunk-based development** | Merge incomplete features to `main` behind a flag — no long-lived branches |
| **Canary releases** | Roll out to 5% → 25% → 100% of users, monitoring metrics at each step |
| **A/B testing** | Serve different implementations to different user groups, measure outcomes |
| **Kill switches** | Instantly disable a broken production feature in seconds — no hotfix deploy needed |
| **Operational degradation** | Disable expensive features under high load to protect core functionality |
| **Environment gating** | A feature available in `dev` but not yet `prod` |

This application provides a **full working implementation** with a REST API management plane and a real-world demo (product e-commerce endpoints) showing each pattern.

---

## Technology Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| **Spring Boot** | 3.4.1 | Application framework |
| **Java** | 17 | Language (LTS) |
| **Maven** | 3.x | Build & dependency management |
| **Spring Data JPA / Hibernate** | via Boot 3.4 | Feature flag persistence |
| **H2 Database** | runtime | In-memory database (swap for PostgreSQL/MySQL in prod) |
| **Spring AOP** | via Boot 3.4 | Declarative `@FeatureToggle` aspect intercept |
| **Lombok** | via Boot 3.4 | Boilerplate reduction (builders, getters, logging) |
| **SpringDoc OpenAPI** | 2.7.0 | Swagger UI and OpenAPI 3 documentation |
| **JUnit 5** | via Boot 3.4 | Test framework |
| **Mockito** | via Boot 3.4 | Mock-based unit testing |
| **MockMvc** | via Boot 3.4 | Web layer slice testing |
| **AssertJ** | via Boot 3.4 | Fluent assertions |

---

## What Are Feature Flags?

A **Feature Flag** is a conditional in your code that routes execution through different paths based on a runtime configuration value. The configuration value can be changed without redeploying code.

```
if (featureFlagService.isEnabled("NEW_CHECKOUT")) {
    // New behaviour — enabled dynamically
    return newCheckoutFlow();
} else {
    // Old behaviour — stable fallback
    return legacyCheckoutFlow();
}
```

### The Feature Flag Lifecycle

```
 Development          Staging               Production
 ─────────────────    ────────────────────  ─────────────────────────────────
 1. Write code     →  2. Test behind flag →  3. Canary (5%) → 25% → 50% → 100%
    behind flag           (flag OFF)                 ↓
                                             4. Flag ON for all
                                                     ↓
                                             5. Remove flag from code (cleanup)
```

> **Flag hygiene is critical.** A flag that is permanently ON becomes dead code and technical debt. Always schedule cleanup when a flag reaches 100% rollout.

---

## The Three Patterns Demonstrated

### Pattern 1 — Declarative `@FeatureToggle` (AOP)

The entire endpoint is blocked by a Spring AOP aspect when the flag is OFF. The method body never executes.

```java
@GetMapping("/search")
@FeatureToggle("PRODUCT_SEARCH")              // ← one annotation
public ResponseEntity<?> searchProducts(...) {
    // Only runs when PRODUCT_SEARCH flag is enabled
    return ResponseEntity.ok(searchEngine.search(query));
}
```

**When the flag is OFF:** Returns `HTTP 503 Service Unavailable` with a clear message.  
**When the flag is ON:** Request proceeds normally.

**Best for:** All-or-nothing feature exposure. Entire endpoints or API versions.

---

### Pattern 2 — Programmatic Inline Check

The endpoint always responds. Internal logic branches on the flag state. The old code path remains as a working fallback.

```java
@GetMapping("/{id}/pricing")
public ResponseEntity<?> getProductPricing(@PathVariable Long id) {
    if (featureFlagService.isEnabled("NEW_PRICING")) {
        // New dynamic pricing engine
        return ResponseEntity.ok(dynamicPricingEngine.calculate(id));
    } else {
        // Legacy pricing — always works
        return ResponseEntity.ok(legacyPricing.getPrice(id));
    }
}
```

**Best for:** Algorithm replacements, behaviour changes, A/B logic inside a method.

---

### Pattern 3 — User-Targeted Percentage Rollout

Different users see different experiences. The same user always gets the same experience (sticky assignment via consistent hashing).

```java
@PostMapping("/checkout")
public ResponseEntity<?> checkout(@RequestParam String userId, ...) {
    if (featureFlagService.isEnabledForUser("BETA_CHECKOUT", userId)) {
        return ResponseEntity.ok(betaCheckoutFlow(userId));  // 50% of users
    } else {
        return ResponseEntity.ok(standardCheckoutFlow(userId));  // other 50%
    }
}
```

**Algorithm:** `bucket = Math.abs((userId + ":" + flagName).hashCode()) % 100`  
If `bucket < rolloutPercentage` → user is IN the feature.

**Best for:** Canary releases, A/B tests, gradual rollouts.

---

## Project Structure

```
springboot-feature-flags/
├── src/
│   ├── main/
│   │   ├── java/com/example/featureflags/
│   │   │   ├── FeatureFlagsApplication.java        # Entry point
│   │   │   ├── annotation/
│   │   │   │   └── FeatureToggle.java              # @FeatureToggle annotation
│   │   │   ├── aspect/
│   │   │   │   └── FeatureFlagAspect.java          # AOP interceptor
│   │   │   ├── config/
│   │   │   │   └── OpenApiConfig.java              # Swagger UI config
│   │   │   ├── controller/
│   │   │   │   ├── FeatureFlagController.java      # Flag management API
│   │   │   │   └── ProductController.java          # Demo: patterns 1, 2, 3
│   │   │   ├── dto/
│   │   │   │   ├── ApiResponse.java                # Standard response envelope
│   │   │   │   ├── FeatureFlagRequest.java         # Create/update payload
│   │   │   │   ├── FeatureFlagResponse.java        # Flag response DTO
│   │   │   │   └── FlagCheckResponse.java          # Evaluation result DTO
│   │   │   ├── entity/
│   │   │   │   └── FeatureFlag.java                # JPA entity
│   │   │   ├── exception/
│   │   │   │   ├── DuplicateFlagNameException.java
│   │   │   │   ├── FeatureDisabledException.java
│   │   │   │   ├── FeatureFlagNotFoundException.java
│   │   │   │   └── GlobalExceptionHandler.java     # Centralised error handling
│   │   │   ├── repository/
│   │   │   │   └── FeatureFlagRepository.java      # JPA repository
│   │   │   └── service/
│   │   │       ├── FeatureFlagService.java         # Service interface
│   │   │       └── impl/
│   │   │           └── FeatureFlagServiceImpl.java # Business logic
│   │   └── resources/
│   │       ├── application.yml                     # Configuration
│   │       └── data.sql                            # Seed data (6 demo flags)
│   └── test/
│       └── java/com/example/featureflags/
│           ├── controller/
│           │   ├── FeatureFlagControllerTest.java  # Web layer tests
│           │   └── ProductControllerTest.java      # AOP + pattern tests
│           └── service/
│               └── FeatureFlagServiceTest.java     # Service unit tests
├── pom.xml
├── .gitignore
└── README.md
```

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.6+

### Run the Application

```bash
# Clone / navigate to the project
cd springboot-feature-flags

# Build and run
mvn spring-boot:run
```

The application starts on **http://localhost:8080**

### Access Swagger UI

Open your browser:

```
http://localhost:8080/swagger-ui.html
```

### Access H2 Console (in-browser database)

```
http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:featureflags
Username: sa
Password: (empty)
```

### Run All Tests

```bash
mvn test
```

---

## API Workflow

### Feature Flag Management API — `/api/v1/flags`

#### 1. List All Flags
```http
GET /api/v1/flags
```
Returns all flags. Use this to see the current state of every flag.

**Response:**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "name": "PRODUCT_SEARCH",
      "enabled": true,
      "rolloutPercentage": 100,
      "environment": "all"
    }
  ]
}
```

---

#### 2. Check if a Flag is Enabled
```http
GET /api/v1/flags/PRODUCT_SEARCH/check
```
Quick boolean evaluation of a flag. Returns `enabled: true` only when the flag is ON and at 100% rollout.

---

#### 3. Check Flag for a Specific User (Canary)
```http
GET /api/v1/flags/BETA_CHECKOUT/check/user/user-abc-123
```
Evaluates the flag for a specific user ID. The same user ID always returns the same result (consistent hashing).

**Response:**
```json
{
  "data": {
    "flagName": "BETA_CHECKOUT",
    "enabled": true,
    "userId": "user-abc-123",
    "reason": "User is within the rollout percentage for this flag",
    "rolloutPercentage": 50
  }
}
```

---

#### 4. Create a New Flag
```http
POST /api/v1/flags
Content-Type: application/json

{
  "name": "MY_FEATURE",
  "description": "New feature for Q2. Remove after full rollout.",
  "enabled": false,
  "rolloutPercentage": 100,
  "environment": "all"
}
```

**Validation rules:**
- `name` must be `SCREAMING_SNAKE_CASE` (e.g. `MY_FEATURE`)
- `rolloutPercentage` must be 0–100
- `name` must be unique

---

#### 5. Toggle a Flag On/Off (Kill Switch)
```http
PATCH /api/v1/flags/1/toggle
```
Flips the `enabled` state. This is the **kill switch** — in a production incident you call this to instantly disable a problematic feature without any redeployment.

---

#### 6. Update a Flag (Adjust Rollout %)
```http
PUT /api/v1/flags/1
Content-Type: application/json

{
  "name": "BETA_CHECKOUT",
  "description": "Increasing rollout to 75%",
  "enabled": true,
  "rolloutPercentage": 75,
  "environment": "prod"
}
```

---

#### 7. Delete a Flag
```http
DELETE /api/v1/flags/1
```
Use this for **flag cleanup** after a feature is fully rolled out and the flag guard has been removed from code.

---

### Product Demo API — `/api/v1/products`

These endpoints demonstrate the three feature flag patterns in an e-commerce context.

#### Workflow: Observe Pattern 1 (Kill Switch)

```
Step 1: GET /api/v1/products/search?query=headphones
        → 200 OK (PRODUCT_SEARCH is enabled by default)

Step 2: PATCH /api/v1/flags/1/toggle
        → Disables PRODUCT_SEARCH

Step 3: GET /api/v1/products/search?query=headphones
        → 503 Service Unavailable (AOP blocked the method)

Step 4: PATCH /api/v1/flags/1/toggle
        → Re-enables PRODUCT_SEARCH

Step 5: GET /api/v1/products/search?query=headphones
        → 200 OK (restored instantly, no deployment)
```

---

#### Workflow: Observe Pattern 2 (Algorithm Switch)

```
Step 1: GET /api/v1/products/1/pricing
        → Returns: pricingEngine: "NEW_DYNAMIC_PRICING_v2", discount: "15%"
          (NEW_PRICING is enabled by default)

Step 2: PATCH /api/v1/flags/3/toggle
        → Disables NEW_PRICING

Step 3: GET /api/v1/products/1/pricing
        → Returns: pricingEngine: "LEGACY_PRICING_v1"
          (graceful degradation — old algorithm still works)
```

---

#### Workflow: Observe Pattern 3 (Canary Rollout)

```
Step 1: POST /api/v1/products/checkout?userId=user-001&productId=1
Step 2: POST /api/v1/products/checkout?userId=user-002&productId=1
Step 3: POST /api/v1/products/checkout?userId=user-003&productId=1
        → Some users get "BETA" experience, others get "STANDARD"
        → The same userId always returns the same experience (sticky)

Step 4: PUT /api/v1/flags/4 with rolloutPercentage: 100
        → All users now get the beta checkout

Step 5: PUT /api/v1/flags/4 with rolloutPercentage: 0
        → All users now get standard checkout
```

---

### Complete API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/flags` | List all feature flags |
| `GET` | `/api/v1/flags/enabled` | List only enabled flags |
| `GET` | `/api/v1/flags/{id}` | Get flag by database ID |
| `GET` | `/api/v1/flags/name/{name}` | Get flag by name |
| `GET` | `/api/v1/flags/{name}/check` | Evaluate flag (global) |
| `GET` | `/api/v1/flags/{name}/check/user/{userId}` | Evaluate flag for user |
| `POST` | `/api/v1/flags` | Create a new flag |
| `PUT` | `/api/v1/flags/{id}` | Update a flag |
| `PATCH` | `/api/v1/flags/{id}/toggle` | Toggle flag on/off |
| `DELETE` | `/api/v1/flags/{id}` | Delete a flag |
| `GET` | `/api/v1/products` | List products (no flag) |
| `GET` | `/api/v1/products/{id}` | Get product (no flag) |
| `GET` | `/api/v1/products/search?query=` | Pattern 1: `PRODUCT_SEARCH` |
| `GET` | `/api/v1/products/{id}/recommendations` | Pattern 1: `PRODUCT_RECOMMENDATIONS` |
| `GET` | `/api/v1/products/dark-mode-preview` | Pattern 1: `DARK_MODE` |
| `GET` | `/api/v1/products/{id}/pricing` | Pattern 2: `NEW_PRICING` |
| `POST` | `/api/v1/products/checkout?userId=&productId=` | Pattern 3: `BETA_CHECKOUT` |

---

## Seeded Feature Flags

The application pre-loads 6 demo flags on startup (`data.sql`):

| ID | Name | Enabled | Rollout % | Pattern | Scenario |
|----|------|---------|-----------|---------|----------|
| 1 | `PRODUCT_SEARCH` | ✅ ON | 100% | Pattern 1 (AOP) | New ElasticSearch engine |
| 2 | `PRODUCT_RECOMMENDATIONS` | ❌ OFF | 100% | Pattern 1 (AOP) | ML recommendations pending validation |
| 3 | `NEW_PRICING` | ✅ ON | 100% | Pattern 2 (programmatic) | Dynamic pricing algorithm v2 |
| 4 | `BETA_CHECKOUT` | ✅ ON | 50% | Pattern 3 (user-targeted) | Redesigned checkout canary |
| 5 | `DARK_MODE` | ❌ OFF | 100% | Pattern 1 (AOP) | UI dark mode in internal beta |
| 6 | `MAINTENANCE_MODE` | ❌ OFF | 100% | Kill switch | DB migration window |

---

## Advantages & Industry Best Practices Applied

### 1. Separation of Deployment from Release
By hiding features behind flags, teams deploy to production continuously (CI/CD) while controlling **when** users see features. This eliminates long-running feature branches and merge conflicts.

### 2. Fail-Safe Default
When a flag is not found in the database, the service returns `false` (feature disabled). This prevents unknown flags from accidentally enabling features — the system fails safe, not open.

### 3. Consistent User Assignment (Sticky Sessions)
The percentage rollout uses `Math.abs((userId + ":" + flagName).hashCode()) % 100` — a deterministic hash. The same user ALWAYS gets the same experience for a given rollout percentage. Users never flip between experiences between page loads or server requests.

### 4. AOP-Driven Declaration (Clean Code)
The `@FeatureToggle` annotation keeps feature gate logic out of business logic. Controllers are clean; adding or removing a flag is a one-line annotation change. This is the same pattern used by LaunchDarkly's Java SDK.

### 5. Standardised API Response Envelope
All endpoints return `ApiResponse<T>` with `success`, `message`, `data`, and `timestamp`. API consumers have a predictable contract that doesn't break when metadata is added.

### 6. HTTP 503 for Disabled Features
Returning `503 Service Unavailable` (not `404 Not Found`) correctly signals that the endpoint **exists** but is **temporarily unavailable**. This enables clients to gracefully degrade or show a "coming soon" message rather than treating it as an error.

### 7. Flag Naming Convention (SCREAMING_SNAKE_CASE)
Enforced by `@Pattern` validation on the request DTO. Consistent naming makes flags searchable in code, logs, and dashboards. Industry tools like LaunchDarkly, Unleash, and Flagsmith all follow this convention.

### 8. Description Requirement
The `description` field in `FeatureFlagRequest` is designed to be mandatory in spirit — good teams document WHY a flag exists and when it should be removed. Stale flags are a significant source of technical debt.

### 9. Centralised Exception Handling
`GlobalExceptionHandler` with `@RestControllerAdvice` ensures all exceptions produce the same response structure. No scattered try-catch blocks in controllers.

### 10. Repository-Based Persistence
Flags in a database (vs. config files) enable:
- Real-time toggling without restart
- Shared state across all application instances in a cluster
- Audit trail (createdAt / updatedAt timestamps)
- Dashboard/admin UI capability

---

## Scaling to Production

### Replace H2 with PostgreSQL

```yaml
# application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/featureflags
    driver-class-name: org.postgresql.Driver
    username: ${DB_USER}
    password: ${DB_PASS}
  jpa:
    database-platform: org.hibernate.dialect.PostgreSQLDialect
    hibernate:
      ddl-auto: validate    # Use Flyway/Liquibase for migrations in prod
```

### Add Redis Caching (Critical for Performance)

Without caching, every `isEnabled()` call hits the database. At 1000 req/s, that's 1000 DB queries per second just for flag evaluation.

```java
@Cacheable(value = "featureFlags", key = "#flagName")
public boolean isEnabled(String flagName) { ... }

@CacheEvict(value = "featureFlags", key = "#result.name")
public FeatureFlagResponse toggleFlag(Long id) { ... }
```

Configure Redis TTL to 30–60 seconds for near-real-time flag updates without DB overload.

### Add Spring Security (Admin Protection)

Flag management (create/update/delete/toggle) should require admin privileges:

```java
// SecurityConfig.java
http.authorizeHttpRequests(auth -> auth
    .requestMatchers(HttpMethod.GET, "/api/v1/flags/**").hasAnyRole("USER", "ADMIN")
    .requestMatchers("/api/v1/flags/**").hasRole("ADMIN")
    .requestMatchers("/api/v1/products/**").permitAll()
);
```

### Add Flyway for Database Migrations

Replace `ddl-auto: create-drop` with Flyway to manage schema changes safely:

```
src/main/resources/db/migration/
├── V1__create_feature_flags_table.sql
├── V2__add_tags_column.sql
└── V3__add_index_on_environment.sql
```

### Consider Dedicated Feature Flag Services

For large-scale production systems (100+ flags, 100M+ users), consider:

| Service | Type | Key Capability |
|---------|------|----------------|
| **LaunchDarkly** | SaaS | Real-time streaming, rich targeting rules |
| **Unleash** | Open source (self-hosted) | Enterprise feature management |
| **Flagsmith** | Open source / SaaS | API-first, segment-based targeting |
| **AWS AppConfig** | Cloud-native | Integrated with AWS ecosystem |
| **Split.io** | SaaS | Built-in A/B test analysis |

The patterns in this codebase (`isEnabled()`, `isEnabledForUser()`, `@FeatureToggle`) mirror the API contracts of these tools — migrating to one of them is a service layer swap, not an architectural rewrite.

### Production Monitoring

Track these metrics per flag:
- Evaluation count (requests hitting the flag check)
- Enable/disable event log (who changed it, when)
- Error rate before/after flag toggle
- Latency of flag evaluation (should be < 1ms with caching)

---

*Built with Spring Boot 3.4 · Java 17 · Demonstrating Industry-Standard Feature Flag Patterns*
