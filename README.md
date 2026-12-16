# Tazza

Personal coffee recipe app: pick a bean, a grinder and a brew method, and get a recipe plus a starting grind setting that improves from your own brew log.

## Status

Early scaffolding: the API serves `/v1/health`, password login with per-device bearer tokens, and roasters and beans. Specs in `openspec/specs` describe the intended behaviour, and `openspec/changes` holds work in progress.

## Prerequisites

Rust (stable), JDK 21 and the Android SDK for the app, Node 26 (LTS) for the OpenSpec CLI (`npm i -g @fission-ai/openspec`), Docker for the API image.

## Layout

| Path | What |
| --- | --- |
| `api/` | Rust workspace: `server` (axum REST API) and `data` (migrations and checked SQL queries on Postgres). `openapi.json` is generated from the code and checked in CI. |
| `app/` | Kotlin/Compose Multiplatform: `shared` (UI, later API client and sync), `androidApp`, `adminWeb` (Kotlin/Wasm admin view). |
| `openspec/` | Specs (`specs/`) and change proposals (`changes/`), managed with [OpenSpec](https://github.com/Fission-AI/OpenSpec). |

## Workflow

Behaviour is described in `openspec/specs`. To change it, propose a change under `openspec/changes/<name>/` (proposal, spec deltas, tasks), implement it, then archive it. Use `openspec list` and `openspec validate --all --strict`.

## API

```
cd api
export DATABASE_URL=postgres://user:pass@localhost/tazza
export TAZZA_ADMIN_USERNAME=admin TAZZA_ADMIN_PASSWORD=...   # first admin, only used while there are no users
cargo run                         # migrates, then serves on :8080 (TAZZA_BIND to change)
cargo run -q -- openapi > openapi.json   # regenerate the committed spec
cargo test                        # needs DATABASE_URL pointing at a Postgres it may create databases in
```

Queries in `api/data/queries/*.sql` are checked against the schema at compile time, so building needs `DATABASE_URL` pointing at a database with the migrations applied (`psql "$DATABASE_URL" -f api/data/migrations/<file>.sql`), or `SQLX_OFFLINE=true` to use the committed cache in `api/data/.sqlx`. After changing a query or migration, refresh the cache:

```
touch data/src/lib.rs
SQLX_OFFLINE_DIR=$PWD/data/.sqlx cargo check -p tazza-data
```

(Delete stale files in `data/.sqlx` first when a query is removed or renamed; CI fails on drift.)

## App

```
cd app
./gradlew :androidApp:assembleDebug
./gradlew :adminWeb:wasmJsBrowserDevelopmentRun
```

The app skeleton has not been built yet (it needs the Android SDK); expect to bump versions in `app/gradle/libs.versions.toml`.

## Container

```
docker build -t tazza-api api
```

Distroless image; it runs migrations at startup (once there are any) and has a `healthcheck` subcommand instead of curl.
