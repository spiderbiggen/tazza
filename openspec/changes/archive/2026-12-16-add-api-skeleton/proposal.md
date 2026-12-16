## Why

The repository has specs but no running service. A compiling API skeleton fixes the project layout, the OpenAPI-as-contract workflow and the container shape before any feature work starts.

## What Changes

- `api/`: axum service with `GET /v1/health`, `openapi` and `healthcheck` subcommands, bind address from `TAZZA_BIND`.
- `api/openapi.json` generated from code and checked in CI.
- Distroless `api/Dockerfile`.
- CI workflow: fmt, clippy, tests, OpenAPI drift check, `openspec validate`.
- `app/`: Gradle skeleton with `shared`, `androidApp` and `adminWeb` modules showing a placeholder screen.

## Impact

- Affected specs: `ops` (health route requirement).
- Affected code: new `api/`, `app/`, `.github/`.

## Out of scope

Database and migrations, auth, any catalog or brew endpoints, OTLP export, generated Kotlin client, backups, Traefik and tunnel configuration.
