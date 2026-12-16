# Tazza: notes for coding agents

Personal coffee recipe app. Monorepo; read `README.md` for layout, commands and configuration.

## Workflow
- Behaviour lives in `openspec/specs/`. Non-trivial changes start as a proposal in `openspec/changes/<name>/` (proposal, spec deltas, tasks); implement, then archive. Run `openspec validate --all --strict` before committing.
- Specs describe what is built. A requirement that is not built (or only partly) carries a `Status: planned.` or `Status: partial. <what is missing>` line before its scenarios. The change that builds it removes or updates that line.
- There are no separate ADR docs; decisions go in specs, proposals and design.md files.

## API commands

Use the Rust toolchain pinned in `api/rust-toolchain.toml` (rustup installs it automatically) and run from `api/`. Renovate bumps that file in its own PR, which is where new clippy lints get fixed; don't switch CI back to floating `stable`. Prefer `--locked` so local checks match CI:

```sh
cargo fmt --all
cargo test --locked --workspace --all-targets --no-fail-fast
cargo test --locked --workspace --doc --no-fail-fast
cargo clippy --locked --all-targets --workspace -- -D warnings   # CI fails on any warning
cargo run -q -- openapi > openapi.json
```

CI (`.github/workflows/ci.yml`) runs fmt, clippy (with the OpenAPI drift check), tests (including the ignored tests that need Postgres, see "Database tests" in `README.md`), the app build and `openspec validate`. Run the relevant ones before finishing a change, and focused tests while iterating.

## API layout

- Rust 2024 Cargo workspace in `api/`. Keep changes in the smallest relevant crate and follow its module, naming, import and error-handling patterns. Use `workspace = true` for dependencies listed in the root `[workspace.dependencies]`, and add new shared ones there.
- `api/server/` is the HTTP API, in two layers that depend inward only. `src/http/` is the transport (routes, handlers, extractors, request and response types, with the error-to-status mapping in `src/error.rs`) and `src/application/` holds the workflows with their own error types, which never see axum or `StatusCode`; `src/auth/` holds the password and token helpers with their own errors. A test (`src/layering.rs`) fails if `application/` or `auth/` mention the http layer.
- `api/data/` owns the SQL: migrations, queries and typed errors.
- `api/openapi.json` is generated from the Rust code. Never hand-edit it; CI fails on drift. Kotlin client types are generated from it.
- The container is distroless (no shell, no system packages): use pure-Rust or statically linked dependencies.

## API conventions
- The workspace lints forbid `unsafe`, deny Clippy's `all` group, warn on pedantic, and allow `missing_panics_doc`, `missing_errors_doc` and `module_name_repetitions`. Do not weaken them, skip tests or suppress failures to make a change pass.
- Avoid `unwrap` and `expect` in production code; propagate errors instead. Tests may use them, and `expect` with a message is fine for invariants and unrecoverable startup setup.
- Prefer iterators over manual loops, unless the iterator chain becomes hard to read.
- Write good doc comments (`///`) on public items you add or change. Keep inline code comments minimal and only for non-obvious "why".
- Use `tracing` (`#[instrument]`, `info!`, etc.), not `println!`.
- Add or update tests for behavior changes, including invalid-input and edge cases. Tests that need Postgres are marked `#[ignore]` with a reason.
- Update `README.md` or the relevant spec when setup, configuration or API behavior changes, and keep this file current when structure, workflows or conventions change.
- Keep code minimal and match the specs; do not add features that are not in a spec or change. Avoid unrelated formatting or refactoring in the same change.
- Personal tables carry `owner_id`; shared catalog tables carry `created_by`. Ids are client-generated UUIDv7; deletes are soft.
- Configuration comes from environment variables; `.env` is for local use. Never print, hard-code or commit secrets.

## Database

- SQL lives in `api/data/queries/` and is checked at compile time by sqlx (`query_file!`, `query_file_as!`); the server crate never writes SQL. Migrations are in `api/data/migrations/` (named `YYYYMMDDHHMMSS_name.sql`) and the API applies them on startup.
- Never edit an existing migration once it is on `main`; add a new one. Migrations are forward-only.
- After changing a query or migration, refresh the offline cache (`cargo sqlx prepare` in `api/data`, against a Postgres with the migrations applied and `DATABASE_URL` set) and commit the `.sqlx/` changes. CI checks queries against the committed cache, so it fails to build if entries are missing.
- `data` functions run against whatever executor the caller passes in and never commit on the caller's behalf. The application layer opens transactions (`data::begin`, `data::commit`) when several writes must be atomic.

## App
- App builds need JDK 21 (Gradle 9.9.4; AGP 9 with built-in Kotlin, so `shared` uses `com.android.kotlin.multiplatform.library` and `androidApp` is a plain Android application module; the Kotlin/Android targets are set to 21). Verified: `./gradlew :androidApp:assembleDebug` and `:adminWeb:wasmJsBrowserDevelopmentWebpack` with the pinned versions in `app/gradle/libs.versions.toml`.

## Git
- Pin GitHub Actions to full commit SHAs with a version comment (e.g. `# v7.0.1`).
- Do not add `Claude-Session` links or other session/thread links to commit messages, files or PR bodies.
- Changes go through pull requests, not direct pushes to `main`.
- Use Conventional Commits for commit messages and PR titles (e.g. `feat(api): add bean endpoints`, `fix(app): ...`, `chore(deps): ...`) so a changelog can be generated later. Scopes: `api`, `app`, `openspec`, `ci`, `deps`.
