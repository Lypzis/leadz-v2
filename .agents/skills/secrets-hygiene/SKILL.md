---
name: secrets-hygiene
description: Use when handling .env files, GitHub secrets, Fly secrets, API tokens, passwords, leaked credentials, or deployment/runtime configuration security in this repo.
---

# Secrets Hygiene

Use this skill whenever secrets, tokens, or runtime credentials are involved.

## Rules

- Never commit `.env`.
- Never commit real secrets, API tokens, passwords, phone IDs, webhook signing secrets, or JWT secrets.
- Use environment variables or secret managers for runtime configuration.
- Keep `.env.example` limited to placeholders.
- Update `.env.example` when adding or renaming required configuration, but use safe placeholder values only.
- Do not put `FLY_API_TOKEN` in Fly app runtime secrets.
- Put `FLY_API_TOKEN` only in GitHub Actions secrets/environment secrets.
- Put Spring runtime credentials in Fly app secrets.
- If a real token or password appears in chat, logs, screenshots, or git history, tell the user to rotate it.

## Local Vs Deploy

Local Compose variables that create infrastructure:

```text
RABBITMQ_DEFAULT_USER
RABBITMQ_DEFAULT_PASS
POSTGRES_DB
POSTGRES_USER
POSTGRES_PASSWORD
```

Spring app variables that connect to infrastructure:

```text
SPRING_RABBITMQ_HOST
SPRING_RABBITMQ_PORT
SPRING_RABBITMQ_USERNAME
SPRING_RABBITMQ_PASSWORD
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_DATA_REDIS_HOST
SPRING_DATA_REDIS_PORT
SPRING_DATA_REDIS_PASSWORD
SPRING_DATA_REDIS_SSL_ENABLED
```

On Fly, API and worker only need the Spring connection variables. The managed DB/RabbitMQ providers own their own creation credentials.

## JDBC URL Shape

For Spring Boot, `SPRING_DATASOURCE_URL` must use the JDBC prefix and should not embed credentials:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://host:port/database?sslmode=require
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=actual-password
```

Do not set a Supabase URI like this as `SPRING_DATASOURCE_URL`:

```text
postgresql://postgres:password@host:5432/postgres
```

That shape can make the driver treat `postgres:password@host` as the hostname and fail with `UnknownHostException`.

## Upstash Redis

The app uses Spring Data Redis over the Redis protocol. Do not set Upstash REST values as `SPRING_DATA_REDIS_HOST`.

Do not use:

```text
UPSTASH_REDIS_REST_URL=https://...
UPSTASH_REDIS_REST_TOKEN=...
```

Instead, find the Upstash Redis endpoint/password and set:

```text
SPRING_DATA_REDIS_HOST=host-from-upstash-redis-endpoint
SPRING_DATA_REDIS_PORT=6379
SPRING_DATA_REDIS_PASSWORD=upstash-redis-password
SPRING_DATA_REDIS_SSL_ENABLED=true
```

## Fly Secrets Usage

- Set API runtime secrets on the API app, currently `leadz-v2`.
- Set worker runtime secrets on the worker app, currently `leadz-v2-worker`.
- GitHub Actions uses `FLY_API_TOKEN` to deploy; application containers do not need that token.
- Fly only displays secret names after creation, not values.

## Checks

Confirm `.env` is ignored:

```bash
git status --short --ignored .env
git ls-files .env
```

List Fly secret names:

```bash
fly secrets list --app leadz-v2
fly secrets list --app leadz-v2-worker
```

Do not expect Fly to show secret values after setting them.
