# Tazza: notes for coding agents

Personal coffee recipe app. Monorepo; read `README.md` for layout, commands and configuration.

## Workflow
- Behaviour lives in `openspec/specs/`. Non-trivial changes start as a proposal in `openspec/changes/<name>/` (proposal, spec deltas, tasks); implement, then archive. Run `openspec validate --all --strict` before committing.
- Specs describe what is built. A requirement that is not built (or only partly) carries a `Status: planned.` or `Status: partial. <what is missing>` line before its scenarios. The change that builds it removes or updates that line.
- There are no separate ADR docs; decisions go in specs, proposals and design.md files.

## API
See `api/AGENTS.md` for the Rust API (commands, layout, conventions and the database workflow).

## App
See `app/AGENTS.md` for the Kotlin/Compose Multiplatform app (build setup, layout and conventions).

## Git
- Pin GitHub Actions to full commit SHAs with a version comment (e.g. `# v7.0.1`).
- Do not add `Claude-Session` links or other session/thread links to commit messages, files or PR bodies.
- Changes go through pull requests, not direct pushes to `main`.
- The API and the app share one version and are released together by a `vX.Y.Z` tag; see "Releases" in `README.md`. Never create a GitHub release by hand.
- Use Conventional Commits for commit messages and PR titles (e.g. `feat(api): add bean endpoints`, `fix(app): ...`, `chore(deps): ...`) so a changelog can be generated later. Scopes: `api`, `app`, `openspec`, `ci`, `deps`.
