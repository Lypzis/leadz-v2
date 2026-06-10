# AGENTS.md

## Repository Expectations

- This is a Java 21 / Spring Boot 3.5 multi-module backend for `Leadz`.
- Prefer small, focused changes that preserve the existing Maven module boundaries.
- Use `rg` for searching and read the relevant module before editing.
- Do not commit secrets. Keep real values in `.env`, Fly secrets, or GitHub Actions secrets.
- Keep `.env.example` useful with safe placeholders when deployment variables change.
- When changing Docker, Compose, Fly, or workflow files, validate the related config locally when possible.

## Project Shape

- `lead-api`: REST API, auth, tenant isolation, rate limiting, webhook ingestion, Swagger/OpenAPI, and Flyway migrations.
- `lead-worker`: RabbitMQ consumer, automation execution, idempotent processing, outbound WhatsApp sending.
- `lead-domain`: shared entities and repositories.
- `lead-contracts`: shared DTOs and enums.
- `docker-compose.yml`: local development stack with API, worker, Postgres, RabbitMQ, and Redis.
- `fly.api.toml`: Fly app config for the public API.
- `fly.worker.toml`: Fly app config for the private background worker.

## Common Commands

Local Docker workflow:

```bash
cp .env.example .env
make up
make ps
make logs SERVICE=lead-api
make logs SERVICE=lead-worker
make down
```

Validate Compose:

```bash
docker compose --env-file .env.example config
```

Build Docker images:

```bash
docker build -f lead-api/Dockerfile -t leadz-api:local .
docker build -f lead-worker/Dockerfile -t leadz-worker:local .
```

Tests are normally run through the Maven Docker image because local Maven may not be installed:

```bash
make test
make test-unit
make test-integration
```

## Docker And CI Notes

- Both application Dockerfiles build from the repository root because `lead-api` and `lead-worker` depend on shared modules.
- Keep the root `.dockerignore` current so Fly and GitHub Actions do not upload `target/`, local IDE files, `.env`, or other local-only artifacts.
- Dockerfiles use BuildKit cache mounts for Maven dependencies. Avoid reintroducing a separate long `dependency:go-offline` step unless there is a strong reason.
- GitHub Actions CI lives in `.github/workflows/ci.yml` and should at least validate Compose and build both images.
- Fly deployment lives in `.github/workflows/fly-deploy.yml` and is manual by default so it does not fail before Fly apps and secrets exist.

## Fly.io Deployment

The intended Fly deployment uses two apps:

- `lead-api`: public HTTP API, Swagger, webhook ingestion, Flyway migrations.
- `lead-worker`: private background worker that consumes RabbitMQ messages.

Runtime dependencies:

- Postgres: Fly Postgres or another managed PostgreSQL provider.
- Redis: Upstash Redis, a Fly-hosted Redis-compatible service, or another managed Redis provider.
- RabbitMQ: CloudAMQP or a small private Fly app running RabbitMQ.

GitHub repository variables:

```text
FLY_API_APP=your-fly-api-app-name
FLY_WORKER_APP=your-fly-worker-app-name
```

GitHub repository secret:

```text
FLY_API_TOKEN=your-fly-deploy-token
```

The deploy workflow runs:

```bash
flyctl deploy --remote-only --config fly.api.toml --app "$FLY_API_APP"
flyctl deploy --remote-only --config fly.worker.toml --app "$FLY_WORKER_APP"
```

Set these secrets on the API Fly app:

```bash
fly secrets set \
  SPRING_RABBITMQ_HOST="your-rabbitmq-host" \
  SPRING_RABBITMQ_PORT="5672" \
  SPRING_RABBITMQ_USERNAME="your-rabbitmq-user" \
  SPRING_RABBITMQ_PASSWORD="your-rabbitmq-password" \
  SPRING_DATA_REDIS_HOST="your-redis-host" \
  SPRING_DATA_REDIS_PORT="6379" \
  SPRING_DATASOURCE_URL="jdbc:postgresql://your-postgres-host:5432/leadz" \
  SPRING_DATASOURCE_USERNAME="your-postgres-user" \
  SPRING_DATASOURCE_PASSWORD="your-postgres-password" \
  JWT_SECRET="replace-with-a-long-random-secret" \
  WHATSAPP_VERIFY_TOKEN="replace-with-your-meta-verify-token" \
  WHATSAPP_APP_SECRET="replace-with-your-meta-app-secret" \
  --app "$FLY_API_APP"
```

Set these secrets on the worker Fly app:

```bash
fly secrets set \
  SPRING_RABBITMQ_HOST="your-rabbitmq-host" \
  SPRING_RABBITMQ_PORT="5672" \
  SPRING_RABBITMQ_USERNAME="your-rabbitmq-user" \
  SPRING_RABBITMQ_PASSWORD="your-rabbitmq-password" \
  SPRING_DATASOURCE_URL="jdbc:postgresql://your-postgres-host:5432/leadz" \
  SPRING_DATASOURCE_USERNAME="your-postgres-user" \
  SPRING_DATASOURCE_PASSWORD="your-postgres-password" \
  WHATSAPP_TOKEN="replace-with-your-meta-graph-token" \
  WHATSAPP_PHONE_ID="replace-with-your-whatsapp-phone-number-id" \
  --app "$FLY_WORKER_APP"
```

For a demo-only deployment, WhatsApp values can be non-production test values if webhook/message-sending flows are not exercised against real Meta APIs.

Create apps once:

```bash
fly apps create "$FLY_API_APP"
fly apps create "$FLY_WORKER_APP"
```

Deploy manually:

```bash
fly deploy --remote-only --config fly.api.toml --app "$FLY_API_APP"
fly deploy --remote-only --config fly.worker.toml --app "$FLY_WORKER_APP"
```

Check status and logs:

```bash
fly status --app "$FLY_API_APP"
fly logs --app "$FLY_API_APP"
fly status --app "$FLY_WORKER_APP"
fly logs --app "$FLY_WORKER_APP"
```

## Current Product State

Leadz is a credible backend MVP with:

- multi-tenant tenant/admin model
- JWT-based admin authentication
- WhatsApp webhook ingestion with signature validation
- RabbitMQ-based async processing
- Redis-backed rate limiting
- idempotent lead processing
- keyword-based automation rules
- outbound WhatsApp message sending
- lead listing and timeline APIs

Known limitations:

- no operator dashboard yet
- simple keyword-matching rule engine
- small action set
- no reporting/analytics layer
- no embedded onboarding flow
- no productized handoff from PriceZ

## Product Direction

Leadz should become a focused WhatsApp automation product for small and medium sellers that need faster lead response, automatic qualification, quote and offer delivery, follow-up flows, and basic pipeline visibility.

Avoid turning Leadz into a generic CRM too early.

## Roadmap Priorities

Phase 1, productize the core:

- Build the first CRM dashboard in Quasar/Vue.
- Add login, tenant settings, and rule management UI.
- Add lead inbox and lead timeline UI.
- Surface WhatsApp connection and tenant phone number configuration.
- Expose queue, retry, and DLQ visibility for admins.
- Improve validation and error messaging around rule creation.

Phase 2, make automations more valuable:

- Add template-based message actions.
- Add delayed follow-up actions.
- Add lead tagging.
- Add richer rule conditions.
- Add rule testing/simulation.
- Add lead status workflows.
- Improve campaign attribution.

Suggested action model evolution:

- `SEND_MESSAGE`
- `CHANGE_STATUS`
- `TAG_LEAD`
- `WAIT`
- `ASSIGN_SEGMENT`

Suggested rule condition evolution:

- keyword contains
- exact match
- starts with
- message count / first message only
- lead-status-based conditions

Phase 3, reporting and operational trust:

- Add delivery and reply reporting.
- Add lead funnel metrics.
- Add rule-level conversion metrics.
- Add failed-send visibility.
- Persist outbound provider message IDs.
- Add audit logs for tenant actions.
- Strengthen admin security controls.

Phase 4, onboarding and growth:

- Add embedded WhatsApp onboarding.
- Add self-serve trial/onboarding path.
- Add plan limits and billing hooks.
- Add scheduler producer for delayed workflows.
- Add n8n integration for advanced users.
- Consider multi-channel only after WhatsApp workflows and dashboard quality are strong.

## High-Leverage Backend Improvements

Prioritize:

1. Persist real outbound provider message IDs.
2. Expand rule actions beyond send-message and change-status.
3. Improve webhook event handling beyond the first simple text message.
4. Add operational visibility around retries, DLQ, and send failures.
5. Harden rate-limiter and tenant-facing error behavior.

## PriceZ To Leadz Strategy

PriceZ should become a top-of-funnel entry point into Leadz, not a hard product merge.

Product roles:

- `PriceZ` helps sellers make pricing decisions.
- `Leadz` helps sellers automate WhatsApp follow-up and lead handling.

Do:

- Use PriceZ results as entry points into WhatsApp workflows.
- Keep Leadz as the deeper automation product.
- Make the handoff contextual and useful.

Do not:

- Clutter PriceZ with generic Leadz banners.
- Force Leadz sign-up in the middle of calculator flows.
- Tightly couple the products too early.

Best initial integration surfaces:

- Add `Send this quote to WhatsApp` or `Copy WhatsApp-ready pricing summary` after calculator results.
- Add contextual Leadz CTAs on high-intent result pages such as marketplace comparison, discount impact, ad spend/ROAS, and bundle pricing.
- Later, pass structured result data from PriceZ to Leadz so Leadz can create quote replies, follow-up templates, and campaign offers.

Suggested handoff data:

- `tool=discount-impact`
- `platform=shopee`
- `price=79.90`
- `profit=12.50`
- `margin=15.6`

Integration phases:

1. Low-friction cross-sell with CTA links, WhatsApp-ready copied summaries, and an optional landing page.
2. Structured result handoff with signed query payloads, temporary integration tokens, or prefilled Leadz onboarding.
3. Price-to-message workflows that turn PriceZ outputs into real Leadz automations.

Recommended first integration:

1. Add WhatsApp-ready share/copy outputs in PriceZ result pages.
2. Add contextual Leadz CTA only on result screens.
3. Create a small landing page explaining Leadz value for PriceZ users.

Future shared architecture, only if the funnel works:

- shared identity or SSO
- shared workspace context
- structured result handoff API
- attribution tracking from PriceZ to Leadz
- eventual unified seller workspace

Short-term order:

1. Build the Leadz dashboard.
2. Expand rule capabilities and message actions.
3. Add reporting and reliability visibility.
4. Add a lightweight PriceZ-to-Leadz CTA and WhatsApp-ready result sharing.
5. Only then build structured handoff between products.
