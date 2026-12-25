# Tazza API: notes for coding agents

Rust workspace for the REST API. Read the root `AGENTS.md` first for the workflow (OpenSpec, PRs, Conventional Commits with the `api` scope) and `README.md` for commands and configuration.

## Commands

Use the Rust toolchain pinned in `api/rust-toolchain.toml` (rustup installs it automatically) and run from this directory. Renovate bumps that file in its own PR, which is where new clippy lints get fixed; don't switch CI back to floating `stable`. Prefer `--locked` so local checks match CI:

```sh
cargo fmt --all
cargo test --locked --workspace --all-targets --no-fail-fast
cargo test --locked --workspace --doc --no-fail-fast
cargo clippy --locked --all-targets --workspace -- -D warnings   # CI fails on any warning
cargo run -q -- openapi > openapi.json
```

CI (`.github/workflows/ci.yml`) runs fmt, clippy (with the OpenAPI drift check), tests (including the ignored tests that need Postgres, see "Database tests" in `README.md`), the app build and `openspec validate`. Run the relevant ones before finishing a change, and focused tests while iterating.

## Layout

- Rust 2024 Cargo workspace in `api/`. Keep changes in the smallest relevant crate and follow its module, naming, import and error-handling patterns. Use `workspace = true` for dependencies listed in the root `[workspace.dependencies]`, and add new shared ones there.
- `api/server/` is the HTTP API, in two layers that depend inward only. `src/http/` is the transport (routes, handlers, extractors, request and response types, with the error-to-status mapping in `src/error.rs`) and `src/application/` holds the workflows with their own error types, which never see axum or `StatusCode`; `src/auth/` holds the password and token helpers and `src/images/` the processing and storage of photos, and `src/shopify/` reads the products of a shop, with their own errors. Requests to an address that a user entered go through `shopify::web::PublicWeb`, which only connects to public addresses. A test (`src/layering.rs`) fails if `application/`, `auth/`, `images/` or `shopify/` mention the http layer.
- `api/data/` owns the SQL: migrations, queries and typed errors.
- `api/openapi.json` is generated from the Rust code. Never hand-edit it; CI fails on drift. Kotlin client types are generated from it.
- The container is distroless (no shell, no system packages): use pure-Rust or statically linked dependencies.

## Conventions
- The workspace lints forbid `unsafe`, deny Clippy's `all` group, warn on pedantic, and allow `missing_panics_doc`, `missing_errors_doc` and `module_name_repetitions`. Do not weaken them, skip tests or suppress failures to make a change pass.
- Avoid `unwrap` and `expect` in production code; propagate errors instead. Tests may use them, and `expect` with a message is fine for invariants and unrecoverable startup setup.
- Prefer iterators over manual loops, unless the iterator chain becomes hard to read.
- Write good doc comments (`///`) on public items you add or change. Keep inline code comments minimal and only for non-obvious "why".
- Use `jiff` for dates and times, not chrono. sqlx has no jiff support of its own, so queries select timestamps as `jiff_sqlx::Timestamp` (`created_at AS "created_at: jiff_sqlx::Timestamp"`) and the http layer converts them with `.to_jiff()`; utoipa has no jiff 1 support, so response fields carry `#[schema(value_type = String, format = DateTime)]`.
- Use `tracing` (`#[instrument]`, `info!`, etc.), not `println!`. Spans are exported with OpenTelemetry when that is configured (`src/telemetry.rs`), so keep `skip_all` on `#[instrument]` and record ids only, never tokens, names or what a user typed.
- Add or update tests for behavior changes, including invalid-input and edge cases. Tests that need Postgres are marked `#[ignore]` with a reason.
- Update `README.md` or the relevant spec when setup, configuration or API behavior changes, and keep this file current when structure, workflows or conventions change.
- Keep code minimal and match the specs; do not add features that are not in a spec or change. Avoid unrelated formatting or refactoring in the same change.
- Personal tables carry `owner_id`; shared catalog tables carry `created_by`. Ids are client-generated UUIDv7; deletes are soft.
- A caller is a bearer token or, for the admin view, the cookie of `src/http/browser.rs`. Read it only through the `Session` extractor, which refuses changes with the cookie from another origin. So a `GET` must never change shared or personal data.
- Rows with a client-made id are written with `PUT /api/v1/<resource>/{id}`, which creates (201) or replaces the whole row (200); `POST` is only for ids the server makes, such as tokens. Insert with `ON CONFLICT (id) DO NOTHING` first, and lock, check and update when nothing was inserted (see `put_bean`), so simultaneous requests are safe. When ownership is the only check, one upsert does the same (see `brews/put.sql`). Someone else's shared row is 403, someone else's personal row and any deleted row 404.
- A shared row may be edited by an admin, and by its creator until someone else uses it; nobody can delete one that is used (409), see `require_editor` and `delete` in `application/catalog.rs`. A new table or column that refers to a shared row goes into the view `catalog_use` and gets a `require_live` trigger (`20261224000400_catalog_use.sql`), because a foreign key does not see soft deletes.
- A table with rows that devices sync has `changed_at` and the trigger `stamp_edit` (`20261224000700_sync.sql`), which sets `updated_at` and refuses an edit that is older than the stored one. Handlers that write a row with a client-made id take `Editor` instead of `Session` and start their transaction with `edit.begin(pool)`, so the `Edited-At` header counts. A personal table also belongs in `queries/sync/deleted.sql` and in `application/sync.rs`.
- Configuration comes from environment variables; `.env` is for local use. Never print, hard-code or commit secrets.

## Database

- SQL lives in `api/data/queries/` and is checked at compile time by sqlx (`query_file!`, `query_file_as!`); the server crate never writes SQL. Migrations are in `api/data/migrations/` (named `YYYYMMDDHHMMSS_name.sql`) and the API applies them on startup.
- Never edit an existing migration once it is on `main`; add a new one. Migrations are forward-only.
- After changing a query or migration, refresh the offline cache (`cargo sqlx prepare` in `api/data`, against a Postgres with the migrations applied and `DATABASE_URL` set) and commit the `.sqlx/` changes. CI checks queries against the committed cache, so it fails to build if entries are missing.
- `data` functions run against whatever executor the caller passes in and never commit on the caller's behalf. The application layer opens transactions (`data::begin`, `data::commit`) when several writes must be atomic.
