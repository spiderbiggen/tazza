# Tazza

Personal coffee recipe app: pick a bean, a grinder and a brew method, and get a recipe plus a starting grind setting that improves from your own brew log.

## Status

Early scaffolding: the API only serves `/v1/health`. Specs in `openspec/specs` describe the intended behaviour, and `openspec/changes` holds work in progress.

## Prerequisites

Rust (the toolchain pinned in `api/rust-toolchain.toml`; rustup installs it), JDK 21 and the Android SDK for the app, Node 26 (LTS) for the OpenSpec CLI (`npm i -g @fission-ai/openspec`), Docker for the API image.

## Layout

| Path | What |
| --- | --- |
| `api/` | Rust workspace with the `server` crate (axum REST API). `openapi.json` is generated from the code and checked in CI. |
| `app/` | Kotlin/Compose Multiplatform: `shared` (UI, later API client and sync), `androidApp`, `adminWeb` (Kotlin/Wasm admin view). |
| `openspec/` | Specs (`specs/`) and change proposals (`changes/`), managed with [OpenSpec](https://github.com/Fission-AI/OpenSpec). |

## Workflow

Behaviour is described in `openspec/specs`. To change it, propose a change under `openspec/changes/<name>/` (proposal, spec deltas, tasks), implement it, then archive it. Use `openspec list` and `openspec validate --all --strict`.

## API

Run from `api/`:

```sh
cargo run                                 # serves on :8080 (TAZZA_BIND to change)
cargo run -q -- openapi > openapi.json    # regenerate the committed spec
cargo fmt --all
cargo clippy --locked --all-targets --workspace -- -D warnings
cargo test --locked --workspace --all-targets --no-fail-fast
```

### Configuration

The API reads its configuration from environment variables; a `.env` file works locally.

| Key        | Default        | Description         |
|------------|----------------|---------------------|
| TAZZA_BIND | `0.0.0.0:8080` | Address to listen on |
| RUST_LOG   | `error`        | Tracing filter      |

## App

```
cd app
./gradlew :androidApp:assembleDebug
./gradlew :adminWeb:wasmJsBrowserDevelopmentRun
```

The app skeleton has not been built yet (it needs the Android SDK); expect to bump versions in `app/gradle/libs.versions.toml`.

## Container

```sh
cd api
docker build -f Local.Dockerfile -t tazza-api .
```

Distroless image that runs as a non-root user, with a `healthcheck` subcommand instead of curl. Releases (a prebuilt static image published from CI) are not set up yet.
