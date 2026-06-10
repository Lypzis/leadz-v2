---
name: fly-deployment
description: Use when working on Fly.io deployment for this repo, including Fly apps, Fly secrets, GitHub Actions deploys, API/worker release order, runtime config, or deployment troubleshooting.
---

# Fly Deployment

Use this skill for Leadz deployment work on Fly.io.

## Mental Model

- API machine/app: `leadz-v2` runs `lead-api`.
- Worker machine/app: `leadz-v2-worker` runs `lead-worker`.
- The API machine is public and owns Flyway migrations.
- The worker machine is private/background and validates the database schema on startup.
- The live API URL is `https://leadz-v2.fly.dev`.
- The worker app is not expected to serve public HTTP traffic.
- Deploy the API before the worker.

## App Configs

- API config: `fly.api.toml`
- Worker config: `fly.worker.toml`
- Deploy workflow: `.github/workflows/fly-deploy.yml`
- CI workflow: `.github/workflows/ci.yml`

GitHub Actions deploys explicitly with:

```bash
flyctl deploy --remote-only --depot=false --wait-timeout=10m --config fly.api.toml --app "$FLY_API_APP"
flyctl deploy --remote-only --depot=false --wait-timeout=10m --config fly.worker.toml --app "$FLY_WORKER_APP"
```

The deploy workflow uses the `production` GitHub environment.

## Deployment Sequence

1. Validate Compose and image builds in CI.
2. Deploy the API app with `fly.api.toml`.
3. Let the API start and run Flyway migrations.
4. Deploy the worker app with `fly.worker.toml`.
5. Check API and worker logs/status.

The worker job should depend on the API deploy job in GitHub Actions.

## GitHub Actions Flow

- Workflow file: `.github/workflows/fly-deploy.yml`.
- Trigger: `workflow_run` after `CI` succeeds on `main`, plus manual `workflow_dispatch`.
- Environment: `production`.
- Required environment variables: `FLY_API_APP`, `FLY_WORKER_APP`.
- Required environment secret: `FLY_API_TOKEN`.
- Job order: `deploy-api` first, then `deploy-worker`.
- Raw pushes to `main` should run CI first. Deploy should stay gated by successful CI.

## Required GitHub Values

Environment variables:

```text
FLY_API_APP
FLY_WORKER_APP
```

Environment secret:

```text
FLY_API_TOKEN
```

`FLY_API_TOKEN` is for GitHub Actions/flyctl only. Do not set it as a Fly app runtime secret.

## Required Fly Runtime Secrets

Set API secrets on `leadz-v2`:

```text
SPRING_RABBITMQ_HOST
SPRING_RABBITMQ_PORT
SPRING_RABBITMQ_USERNAME
SPRING_RABBITMQ_PASSWORD
SPRING_RABBITMQ_VIRTUAL_HOST
SPRING_RABBITMQ_SSL_ENABLED
SPRING_DATA_REDIS_HOST
SPRING_DATA_REDIS_PORT
SPRING_DATA_REDIS_PASSWORD
SPRING_DATA_REDIS_SSL_ENABLED
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
JWT_SECRET
WHATSAPP_VERIFY_TOKEN
WHATSAPP_APP_SECRET
```

Set worker secrets on `leadz-v2-worker`:

```text
SPRING_RABBITMQ_HOST
SPRING_RABBITMQ_PORT
SPRING_RABBITMQ_USERNAME
SPRING_RABBITMQ_PASSWORD
SPRING_RABBITMQ_VIRTUAL_HOST
SPRING_RABBITMQ_SSL_ENABLED
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
WHATSAPP_TOKEN
WHATSAPP_PHONE_ID
```

Do not set local infrastructure creation variables on API/worker Fly apps:

```text
RABBITMQ_DEFAULT_USER
RABBITMQ_DEFAULT_PASS
POSTGRES_DB
POSTGRES_USER
POSTGRES_PASSWORD
```

Those are for local Compose or for configuring the actual managed infrastructure service.

## Managed Provider Notes

- Supabase Postgres: use `jdbc:postgresql://host:5432/postgres?sslmode=require`; put username/password in separate Spring datasource secrets.
- CloudAMQP: split `amqps://user:password@host/vhost` into host, port `5671`, username, password, virtual host, and `SPRING_RABBITMQ_SSL_ENABLED=true`.
- Upstash Redis: use Redis protocol host/password/TLS settings, not `UPSTASH_REDIS_REST_URL` or `UPSTASH_REDIS_REST_TOKEN`.

## Checks

Before deploy:

```bash
docker compose --env-file .env.example config
fly secrets list --app leadz-v2
fly secrets list --app leadz-v2-worker
```

After deploy:

```bash
fly logs --app leadz-v2
fly logs --app leadz-v2-worker
fly status --app leadz-v2
fly status --app leadz-v2-worker
```

## Troubleshooting

- If the app cannot resolve `postgres`, `rabbitmq`, or `redis`, the Fly secrets are using local Compose hostnames. Replace them with real managed/internal service hosts.
- If logs show `UnknownHostException: postgres:<password>@db...supabase.co`, the Supabase URI was set directly. Use `jdbc:postgresql://db...supabase.co:5432/postgres?sslmode=require` as `SPRING_DATASOURCE_URL`, and put username/password in `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`.
- If the worker fails on schema validation, verify the API deployed first and Flyway migrations ran.
- If GitHub Actions cannot read variables/secrets, confirm the job has `environment: production`.
- If deploy fails at `Waiting for depot builder` or a Depot `GetBuildKitConnection` timeout, use `--depot=false` to fall back to Fly's legacy remote builder.
- If Fly says the app is not listening on `0.0.0.0:8080` and only `/.fly/hallpass` is listening, inspect app logs first. The Spring app probably crashed before Tomcat bound the port.
- If a pasted token appears in chat or logs, tell the user to rotate it.
