# Tazza: notes for coding agents

Personal coffee recipe app. Monorepo; read `README.md` for layout and commands.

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

CI (`.github/workflows/ci.yml`) runs fmt, clippy (with the OpenAPI drift check), tests, the app build and `openspec validate`. Run the relevant ones before finishing a change, and focused tests while iterating.

## API layout and conventions

- Rust 2024 Cargo workspace in `api/`. Keep changes in the smallest relevant crate and follow its module, naming, import and error-handling patterns. Use `workspace = true` for dependencies listed in the root `[workspace.dependencies]`, and add new shared ones there.
- `api/openapi.json` is generated from the Rust code. Never hand-edit it; CI fails on drift. Kotlin client types are generated from it.
- The container is distroless (no shell, no system packages): use pure-Rust or statically linked dependencies.
- The workspace lints forbid `unsafe`, deny Clippy's `all` group, warn on pedantic, and allow `missing_panics_doc`, `missing_errors_doc` and `module_name_repetitions`. Do not weaken them, skip tests or suppress failures to make a change pass.
- Avoid `unwrap` and `expect` in production code; propagate errors instead. Tests may use them, and `expect` with a message is fine for invariants and unrecoverable startup setup.
- Prefer iterators over manual loops, unless the iterator chain becomes hard to read.
- Write good doc comments (`///`) on public items you add or change. Keep inline code comments minimal and only for non-obvious "why".
- Use `tracing` (`#[instrument]`, `info!`, etc.), not `println!`.
- Add or update tests for behavior changes, including invalid-input and edge cases.
- Update `README.md` or the relevant spec when setup, configuration or API behavior changes, and keep this file current when structure, workflows or conventions change.
- Keep code minimal and match the specs; do not add features that are not in a spec or change. Avoid unrelated formatting or refactoring in the same change.
- Personal tables carry `owner_id`; shared catalog tables carry `created_by`. Ids are client-generated UUIDv7; deletes are soft.
- Configuration comes from environment variables; `.env` is for local use. Never print, hard-code or commit secrets.

## App
See `app/AGENTS.md` for the Kotlin/Compose Multiplatform app (build setup, layout and conventions).

## Git
- Pin GitHub Actions to full commit SHAs with a version comment (e.g. `# v7.0.1`).
- Do not add `Claude-Session` links or other session/thread links to commit messages, files or PR bodies.
- Changes go through pull requests, not direct pushes to `main`.
- Use Conventional Commits for commit messages and PR titles (e.g. `feat(api): add bean endpoints`, `fix(app): ...`, `chore(deps): ...`) so a changelog can be generated later. Scopes: `api`, `app`, `openspec`, `ci`, `deps`.
