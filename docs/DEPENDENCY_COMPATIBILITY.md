# Nexa Services — Dependency Compatibility Notes

## Spring Boot 4.2.x baseline

Spring Boot 4.2.0 was released 19 November 2026 and is built on:

- Spring Framework 7.1.0+
- Jakarta EE 11 (namespace: `jakarta.*`)
- Hibernate ORM 7.x
- Tomcat 11.0.x (embedded, Servlet 6.1)
- Java 17 minimum; Java 25 and 27 tested and supported

All dependencies must use `jakarta.*` imports, not `javax.*`.

Reference: https://docs.spring.io/spring-boot/system-requirements.html

## Managed dependencies (use BOM versions — no explicit version in pom.xml)

| Dependency | Notes |
|---|---|
| `spring-boot-starter-web` | Spring MVC, Jackson |
| `spring-boot-starter-security` | Spring Security |
| `spring-boot-starter-data-jpa` | Hibernate 7 + Spring Data |
| `spring-boot-starter-validation` | Hibernate Validator (Jakarta EE 11) |
| `spring-boot-starter-mail` | Spring Mail / JavaMail API |
| `spring-boot-starter-test` | JUnit 5, MockMvc, Mockito |
| `flyway-core` | Schema migrations |
| `postgresql` | PostgreSQL JDBC driver |
| `spring-boot-starter-actuator` | Health and info endpoints |

## Rate limiting — Bucket4j (selected)

**Decision:** Use `com.bucket4j:bucket4j_jdk17-core` directly. Do not use the `bucket4j-spring-boot-starter`, which requires a cache backend (JCache/Hazelcast/Redis) in its 0.20.x restructured form; that is unnecessary overhead for a single-instance in-memory lab deployment.

**Evaluation:**

| Criterion | Bucket4j | Resilience4j |
|---|---|---|
| Java 25 compatibility | Yes — uses `bucket4j_jdk17-core` artifact, pure Java, no JDK-version-specific dependencies | Yes |
| Spring Boot 4.2.x compatibility | Core library has no Spring dependency; wraps into a servlet filter or service bean manually | Resilience4j Spring Boot starter targets Boot 3.x; Boot 4 support unclear as of Dec 2026 |
| In-memory local bucket | First-class: `Bucket.builder().addLimit(...).build()` | Via `@RateLimiter` with `SimpleBucketConfiguration` |
| Per-IP and per-account limits | Manual: use `ConcurrentHashMap<String, Bucket>` keyed by normalised IP or email hash | Requires separate rate-limiter instances |
| Testability | Buckets are plain objects; trivially injectable and replaceable in tests | Annotation-based; harder to test in isolation |
| Starter compatibility risk | No starter needed — zero risk | Boot 4 starter risk unresolved |

**Verdict:** Bucket4j core (`bucket4j_jdk17-core`) is the correct choice. It is a pure Java library with no framework coupling, actively maintained (8.23.x as of late 2026), and straightforward to wire manually.

**Version:** `8.23.x` (use the latest stable patch from Maven Central at project generation time).  
This version is not managed by the Spring Boot BOM. Document the pinned version in `pom.xml` with a comment.

**Single-instance limitation:** The in-memory bucket store resets when the JVM restarts. Rate-limit counters are not shared across instances. This is acceptable for the single-instance lab deployment. Document this in `docs/INSTRUCTOR_GUIDE.md`.

**Implementation approach:**
- `RateLimiterService` in `com.nexaservices.security`: holds a `ConcurrentHashMap<String, Bucket>` keyed by normalised identifier (IP address for the request endpoint; lowercase normalised email for the confirm endpoint).
- Returns `HTTP 429 Too Many Requests` when the bucket is exhausted.
- Both endpoints return an identical response body regardless of whether the account exists, to avoid enumeration via response differences.
- Limits are configurable via `application.yml` properties:
  - `app.rate-limit.reset-request.capacity` (default: 5)
  - `app.rate-limit.reset-request.refill-minutes` (default: 15)
  - `app.rate-limit.reset-confirm.capacity` (default: 10)
  - `app.rate-limit.reset-confirm.refill-minutes` (default: 60)

## Email delivery — Mailpit (selected)

**Decision:** Use Mailpit as the local SMTP sink for the lab environment.

- The backend sends reset emails through Mailpit's SMTP server (`mailpit:1025` on the internal Docker network).
- Students access the Mailpit web interface to retrieve their synthetic reset email and copy the token link.
- Mailpit is accessible only within the lab Docker network; its web UI port is exposed on the lab host but not to the public internet.
- No real email is ever sent. All seeded accounts use synthetic `@lab.nexaservices.internal` addresses.

**Spring integration:** `spring-boot-starter-mail` → configure `spring.mail.host=mailpit` and `spring.mail.port=1025` via environment variables. No authentication required for Mailpit's internal SMTP.

**Mailpit Docker image:** `axllent/mailpit` (official).

**Ports (lab deployment):**
- SMTP: `mailpit:1025` — internal Docker network only, no host-port binding
- Web UI: `8025` — host-bound, restricted to instructor network segment if possible

## Other dependencies requiring compatibility verification

| Dependency | Artifact | Risk | Status |
|---|---|---|---|
| Flyway | `flyway-core` | Flyway 11.x targets Jakarta EE 10+; Flyway 11.x.x in Spring Boot BOM | Use BOM-managed version; verify on first build |
| Testcontainers | `spring-boot-testcontainers` | 1.20+ for JUnit 5 / PostgreSQL 16 | Managed by Spring Boot BOM |
| MapStruct | `mapstruct` | 1.6+ required for Jakarta EE | Not introduced yet; verify before adding |

## Verification procedure

Before adding any new dependency:

1. Confirm the library uses `jakarta.*` and not `javax.*`.
2. Check whether the Spring Boot 4.2.x BOM manages a compatible version.
3. If not managed by BOM, check the library's release notes for Spring Framework 7 / Jakarta EE 11 support.
4. Add an explicit version and document the reason in this file.
5. Run `mvn clean verify` after adding any dependency.
