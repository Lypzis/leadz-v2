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

## Behavioral Rules

- API owns database migrations under `lead-api/src/main/resources/db/migration`.
- Keep `spring.jpa.hibernate.ddl-auto=validate` behavior.
- Worker should not introduce schema mutations.
- Tenant isolation must remain explicit and test-covered when touching tenant-scoped queries.
- Webhook signature validation must remain intact for WhatsApp POST handling.
- Message processing should stay idempotent.
- Avoid coupling PriceZ directly into core Leadz services before a structured handoff is designed.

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
