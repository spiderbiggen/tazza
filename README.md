# Tazza

Personal coffee recipe app: pick a bean, a grinder and a brew method, and get a recipe plus a starting grind setting that improves from your own brew log.

## Layout

| Path | What |
| --- | --- |
| `api/` | Rust (axum) REST API on Postgres. `openapi.json` is generated from the code and checked in CI. |
| `app/` | Kotlin/Compose Multiplatform: `shared` (UI, later API client and sync), `androidApp`, `adminWeb` (Kotlin/Wasm admin view). |
| `openspec/` | Specs (`specs/`) and change proposals (`changes/`), managed with [OpenSpec](https://github.com/Fission-AI/OpenSpec). |

## Workflow

Behaviour is described in `openspec/specs`. To change it, propose a change under `openspec/changes/<name>/` (proposal, spec deltas, tasks), implement it, then archive it. Use `openspec list` and `openspec validate --all --strict`.

## API

```
cd api
cargo run                         # serves on :8080 (TAZZA_BIND to change)
cargo run -q -- openapi > openapi.json   # regenerate the committed spec
cargo test
```

## App

```
cd app
./gradlew :androidApp:assembleDebug
./gradlew :adminWeb:wasmJsBrowserDevelopmentRun
```

The app skeleton has not been built yet (it needs the Android SDK); expect to bump versions in `app/gradle/libs.versions.toml`.
