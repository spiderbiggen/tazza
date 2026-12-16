# Tazza app: notes for coding agents

Kotlin/Compose Multiplatform client. Read the root `AGENTS.md` first for the workflow (OpenSpec, PRs, Conventional Commits with the `app` scope) and `README.md` for commands.

## Build

- Needs JDK 21 and the Android SDK. Gradle 9.9.4; AGP 9 with built-in Kotlin, so `shared` uses `com.android.kotlin.multiplatform.library` and `androidApp` is a plain Android application module. Kotlin and Android targets are set to 21.
- Versions live in `gradle/libs.versions.toml`; add dependencies there, not inline in a module. Renovate bumps them, so don't pin ad hoc.
- Verified with the pinned versions: `./gradlew :androidApp:assembleDebug` and `./gradlew :adminWeb:wasmJsBrowserDevelopmentWebpack`. CI runs the app build; run the relevant task before finishing a change.
- Don't commit `local.properties`, keystores or anything else machine-specific.

## Layout

- `shared/` holds the UI and logic used by every target (`commonMain`), plus the API client and sync later. Put platform code behind `expect`/`actual` only when common code cannot do it.
- `androidApp/` is the Android entry point and `adminWeb/` the Kotlin/Wasm admin view. Keep them thin: no business logic outside `shared`.
- API types and the client are generated from `api/openapi.json`. Never hand-edit generated code or the spec; change the Rust API and regenerate.

## Conventions

- Follow the official Kotlin style (`kotlin.code.style=official`) and `.editorconfig`. Match the surrounding module's naming and package structure (`dev.tazza.*`).
- Prefer immutable data, `val` and expression bodies; model UI state as a single state object per screen and keep composables free of side effects.
- Avoid `!!` and unchecked casts; handle failures explicitly (a result type or sealed state) and show them in the UI.
- Write KDoc on public declarations you add or change; keep inline comments for non-obvious "why".
- No logging of tokens or other secrets; the bearer token is stored with platform secure storage, never in plain preferences or source.
- Add or update tests for behaviour changes, including invalid input and edge cases, and say when a change could not be verified on a device.
- Dark mode is the primary theme (warm, coffee-brown tones); check both themes when touching UI.
- Keep changes minimal and match the specs in `openspec/specs/`; don't add features that aren't in a spec or change. Avoid unrelated formatting or refactoring.
