---
name: secrets-hygiene
description: Use when handling .env files, GitHub secrets, Fly secrets, API tokens, passwords, leaked credentials, or deployment/runtime configuration security in this repo.
---

# Secrets Hygiene

Use this skill whenever secrets, tokens, or runtime credentials are involved.

## Rules

- Never commit `.env`.
- Keep `.env.example` limited to placeholders.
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
```

On Fly, API and worker only need the Spring connection variables. The managed DB/RabbitMQ providers own their own creation credentials.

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
