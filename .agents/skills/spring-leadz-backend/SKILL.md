---
name: spring-leadz-backend
description: Use when modifying the Leadz Java/Spring Boot backend, including controllers, services, JPA entities/repositories, RabbitMQ processing, Flyway migrations, tests, or module dependencies.
---

# Spring Leadz Backend

Use this skill for backend changes in the Java/Spring Boot services.

## Modules

- `lead-api`: REST API, authentication, tenant isolation, rate limiting, webhook ingestion, Swagger/OpenAPI, Flyway migrations.
- `lead-worker`: RabbitMQ consumer, automation execution, idempotency, outbound WhatsApp sending.
- `lead-domain`: shared JPA entities and repositories.
- `lead-contracts`: shared DTOs and enums.

Keep module boundaries intact. Prefer shared contracts in `lead-contracts` and shared persistence types in `lead-domain`.

## Package Conventions

- Keep Java packages under the existing `com.lypzis.*` roots.
- Match the current package-by-role style: `controller`, `service`, `config`, `security`, `dto`, `exception`, `entity`, and `repository`.
- Put REST request/response types used only by `lead-api` in `lead-api/.../dto`.
- Put cross-service DTOs/enums in `lead-contracts`.
- Put JPA entities and repositories only in `lead-domain`.
- Keep Flyway SQL migrations in `lead-api/src/main/resources/db/migration`.

## Coding Standards

- Follow existing Spring Boot and Lombok patterns in nearby files.
- Prefer constructor injection with `@RequiredArgsConstructor`.
- Keep controllers thin; put business logic in services.
- Keep external provider calls behind service boundaries such as WhatsApp sender services.
- Use typed DTOs/enums instead of unstructured maps when the payload is owned by this codebase.
- Do not introduce broad refactors while implementing a narrow behavior change.

## Dependency Injection Rules

- Use Spring-managed beans for services, configs, listeners, senders, and reusable utilities.
- Prefer `final` fields plus constructor injection.
- Avoid field injection.
- Avoid static mutable state for request, tenant, or processing context.
- Do not instantiate repositories, services, or senders manually with `new` outside tests.

## Exception Handling Rules

- Use existing domain exceptions where they fit, such as `UnauthorizedException`, `ResourceNotFoundException`, `RateLimitExceededException`, and `NonRetryableProcessingException`.
- Let API-facing exceptions flow through `GlobalExceptionHandler`.
- Do not leak secrets, tokens, signatures, or raw credentials in exception messages or logs.
- For worker processing, distinguish retryable failures from non-retryable payload/business failures.
- Preserve webhook behavior: invalid signatures should be rejected; valid but irrelevant webhook events can be ignored safely.

## Behavioral Rules

- API owns database migrations under `lead-api/src/main/resources/db/migration`.
- Keep `spring.jpa.hibernate.ddl-auto=validate` behavior.
- Worker should not introduce schema mutations.
- Tenant isolation must remain explicit and test-covered when touching tenant-scoped queries.
- Webhook signature validation must remain intact for WhatsApp POST handling.
- Message processing should stay idempotent.
- Avoid coupling PriceZ directly into core Leadz services before a structured handoff is designed.

## Test Expectations

- Add or update tests for changed controller, service, security, queue, or automation behavior.
- Keep tenant isolation covered when changing tenant-scoped access.
- Keep webhook signature validation covered when touching webhook code.
- Keep idempotency covered when changing listener or processing logic.
- For migrations, prefer tests or startup validation that would catch schema/entity drift.
- If tests cannot be run, report that clearly with the reason.

## Common Commands

Tests are usually run through Docker because local Maven may not be installed:

```bash
make test
make test-unit
make test-integration
```

Target a test class:

```bash
make test FILE=LeadServiceTest
```

Manual Maven via Docker:

```bash
docker run --rm \
  -v "$PWD:/app" \
  -w /app \
  -v "$HOME/.m2:/root/.m2" \
  maven:3.9.9-eclipse-temurin-21 \
  mvn -B -ntp -f pom.xml -pl lead-api -am test
```

## Change Guidance

- For API endpoint changes, update or add controller/service tests.
- For migrations, add a new `V#__description.sql`; do not edit old applied migrations unless the project has not shipped them anywhere.
- For queue behavior, inspect `RabbitConfig`, listener code, retry/DLQ behavior, and idempotency tests.
- For WhatsApp sending, keep external API calls isolated behind service boundaries so demo/test modes remain possible.
- For auth/JWT changes, check `TenantContextFilter`, `JwtTokenService`, and tenant-scoped tests.
