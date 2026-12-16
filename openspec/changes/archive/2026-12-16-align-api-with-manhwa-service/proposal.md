## Why

The API was written before its conventions were settled. Stefan's other Rust service (`manhwa-service`) already has a layout, lint set, database contract and tooling that he maintains; using the same here keeps both codebases familiar and lets fixes and habits carry over.

## What Changes

- `api/` follows the `manhwa-service` structure: a pinned toolchain (`rust-toolchain.toml`), workspace lints (forbid `unsafe`, Clippy `all` denied and `pedantic` warned) and shared `[workspace.dependencies]`.
- The `data` crate (renamed from `tazza-data`) is a toolkit of executor-generic, `#[instrument]`ed query functions with typed errors; callers own transactions. SQL files and migrations use the same style, with dated migration names, chrono timestamps and `tls-rustls-aws-lc-rs`.
- The `server` crate is split into `http` (transport), `application` (workflows with their own errors) and `auth` (password and token helpers), with a test that keeps the inner layers free of axum.
- The database is configured with the libpq `PG*` variables, like `manhwa-service`, instead of `DATABASE_URL` (which stays the compile-time and test variable for sqlx).
- Database tests are `#[ignore]`d and run in CI with `--include-ignored`; CI is split into `fmt`, `lint` (clippy and the OpenAPI drift check), `test`, `app` and `openspec`.
- Docker: `api/Local.Dockerfile` builds from source for `linux/amd64` and `linux/arm64` on a pinned Rust image and runs on distroless `cc-debian13`.
- `AGENTS.md` and `README.md` document the conventions; `.editorconfig` and `.worktreeinclude` are added.

## Impact

- Affected specs: `ops` (database configuration, deployment status).
- Affected code: all of `api/`, `.github/workflows/ci.yml`, `AGENTS.md`, `README.md`.

## Out of scope

The release workflow (a `vX.Y.Z` tag publishing static musl images through `service.Dockerfile`), OpenTelemetry export, switching authentication to JWTs with refresh tokens, and the `domain` and `test-support` crates, which `manhwa-service` needs for its worker and which this API has no use for yet.
