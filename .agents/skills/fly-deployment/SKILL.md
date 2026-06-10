---
name: fly-deployment
description: Use when working on Fly.io deployment for this repo, including Fly apps, Fly secrets, GitHub Actions deploys, API/worker release order, runtime config, or deployment troubleshooting.
---

# Fly Deployment

Use this skill for Leadz deployment work on Fly.io.

## Mental Model

- `leadz-v2` is the Fly app for `lead-api`.
- `leadz-v2-worker` is the Fly app for `lead-worker`.
- The API app is public and owns Flyway migrations.
- The worker app is private/background and validates the database schema on startup.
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
SPRING_DATA_REDIS_HOST
SPRING_DATA_REDIS_PORT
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
- If the worker fails on schema validation, verify the API deployed first and Flyway migrations ran.
- If GitHub Actions cannot read variables/secrets, confirm the job has `environment: production`.
- If deploy fails at `Waiting for depot builder` or a Depot `GetBuildKitConnection` timeout, use `--depot=false` to fall back to Fly's legacy remote builder.
- If a pasted token appears in chat or logs, tell the user to rotate it.
