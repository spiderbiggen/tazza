# Tazza: notes for coding agents

Personal coffee recipe app. Monorepo; read `README.md` for layout and commands.

## Workflow
- Behaviour lives in `openspec/specs/`. Non-trivial changes start as a proposal in `openspec/changes/<name>/` (proposal, spec deltas, tasks); implement, then archive. Run `openspec validate --all --strict` before committing.
- Specs describe what is built. A requirement that is not built (or only partly) carries a `Status: planned.` or `Status: partial. <what is missing>` line before its scenarios. The change that builds it removes or updates that line.
- There are no separate ADR docs; decisions go in specs, proposals and design.md files.

## Rules
- `api/openapi.json` is generated from the Rust code (`cd api && cargo run -q -- openapi > openapi.json`). Never hand-edit it; CI fails on drift. Kotlin client types are generated from it.
- SQL lives in `api/data` (migrations and `queries/*.sql`, run with `query_file!`/`query_file_as!`); the server crate never writes SQL. After changing a query or migration, refresh the `api/data/.sqlx` cache (see README); CI fails if it is stale.
- API checks: `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test`.
- The container is distroless (no shell, no system packages): use pure-Rust or statically linked dependencies.
- Personal tables carry `owner_id`; shared catalog tables carry `created_by`. Ids are client-generated UUIDv7; deletes are soft.
- Keep code minimal and match the specs; do not add features that are not in a spec or change.
- App builds need JDK 21 (Gradle 9.9.4; AGP 9 with built-in Kotlin, so `shared` uses `com.android.kotlin.multiplatform.library` and `androidApp` is a plain Android application module; the Kotlin/Android targets are set to 21). Verified: `./gradlew :androidApp:assembleDebug` and `:adminWeb:wasmJsBrowserDevelopmentWebpack` with the pinned versions in `app/gradle/libs.versions.toml`.
- Pin GitHub Actions to full commit SHAs with a version comment (e.g. `# v7.0.1`).
- Do not add `Claude-Session` links or other session/thread links to commit messages, files or PR bodies.
- Changes go through pull requests, not direct pushes to `main`.
- Use Conventional Commits for commit messages and PR titles (e.g. `feat(api): add bean endpoints`, `fix(app): ...`, `chore(deps): ...`) so a changelog can be generated later. Scopes: `api`, `app`, `openspec`, `ci`, `deps`.
