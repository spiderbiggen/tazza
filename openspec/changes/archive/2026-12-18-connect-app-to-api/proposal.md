## Why

The app has layered modules (`domain`, `data`, `design`, `presentation`) but `:data` is empty and nothing talks to the API. Before any screen can show beans or roasters, the app needs a typed client for the REST API and repositories that the UI reaches only through `domain` interfaces.

## What Changes

- Generate Kotlin API types and a Ktor client from `api/openapi.json` into `:data` at build time. Nothing generated is committed or hand-edited.
- Add domain types and repository interfaces in `:domain` for the slice the API already serves: roasters, beans, flavour tags, and device-token login/logout. Fallible operations return Arrow `Either`.
- Implement those repositories in `:data` on top of the generated client, mapping API models to domain types and HTTP failures to typed domain errors.
- Store the bearer token behind a `domain` interface (`TokenStore`); `:data` supplies a platform implementation (Android secure storage, in-memory on Wasm for now).
- Wire everything with Koin in `androidApp` and `adminWeb`; `:presentation` only sees interfaces.
- Add a configurable API base URL per entry point.

## Impact

- Affected specs: new `app-api-client`; the `Status:` lines in `app-architecture` are updated as the tasks land.
- Affected code: `app/domain`, `app/data`, `app/androidApp`, `app/adminWeb`, `app/gradle/libs.versions.toml`, `app/AGENTS.md`, `README.md`.
- No API changes. If the generated client exposes a gap in `openapi.json`, it is fixed in a separate API PR.

## Delivery

Small stacked PRs, one concern each: (1) this change, (2) client generation in `:data`, (3) domain types, repository interfaces and implementations, (4) Koin wiring and the per-platform Ktor engine, (5) token storage, login and the configurable base URL.

## Out of scope

Screens and navigation, offline cache and sync (`sync` spec), brews, bags, recipes and gear endpoints (not served by the API yet), user signup, image upload, token refresh.
