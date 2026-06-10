---
name: docker-ci
description: Use when changing Dockerfiles, docker-compose.yml, .dockerignore, or GitHub Actions CI for this Java/Spring multi-module repo.
---

# Docker And CI

Use this skill for Docker, Compose, and CI work in Leadz.

## Repo Shape

Both app images build from the repository root because `lead-api` and `lead-worker` depend on shared modules:

- `lead-contracts`
- `lead-domain`
- `lead-api`
- `lead-worker`

## Docker Rules

- Keep the root `.dockerignore` current.
- Do not copy `.env` into images.
- Preserve BuildKit cache mounts for Maven dependencies.
- Avoid reintroducing a separate long `dependency:go-offline` step unless there is strong evidence it helps.
- Build `lead-api` with `lead-api/Dockerfile`.
- Build `lead-worker` with `lead-worker/Dockerfile`.

## Validation Commands

Validate Compose:

```bash
docker compose --env-file .env.example config
```

Build images:

```bash
docker build -f lead-api/Dockerfile -t leadz-api:local .
docker build -f lead-worker/Dockerfile -t leadz-worker:local .
```

Run local stack:

```bash
make up
make ps
make logs SERVICE=lead-api
make logs SERVICE=lead-worker
make down
```

## GitHub Actions

- CI workflow: `.github/workflows/ci.yml`
- Deploy workflow: `.github/workflows/fly-deploy.yml`

CI should validate Compose and build both app images. Prefer Docker Buildx cache scopes per image.

## Local Env Notes

For local Compose, these pairs must agree:

```text
SPRING_RABBITMQ_USERNAME == RABBITMQ_DEFAULT_USER
SPRING_RABBITMQ_PASSWORD == RABBITMQ_DEFAULT_PASS
SPRING_DATASOURCE_USERNAME == POSTGRES_USER
SPRING_DATASOURCE_PASSWORD == POSTGRES_PASSWORD
```

If changing local Postgres credentials after a volume exists, reset the DB volume:

```bash
make reset-db
```
