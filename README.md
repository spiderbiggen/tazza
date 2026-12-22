# Tazza

Personal coffee recipe app: pick a bean, a grinder and a brew method, and get a recipe plus a starting grind setting that improves from your own brew log.

## Status

Early scaffolding: the API serves `/v1/health`, password login with per-device bearer tokens, and roasters and beans. The app and the admin view list the beans in the catalog and show the details of one; nothing can be added or changed from them yet. Specs in `openspec/specs` describe the intended behaviour, and `openspec/changes` holds work in progress.

## Prerequisites

Rust (the toolchain pinned in `api/rust-toolchain.toml`; rustup installs it), JDK 21 and the Android SDK for the app, Node 26 (LTS) for the OpenSpec CLI (`npm i -g @fission-ai/openspec`), Docker for the API image.

## Layout

| Path | What |
| --- | --- |
| `api/` | Rust workspace: `server` (axum REST API) and `data` (migrations and compile-time checked SQL on Postgres). `openapi.json` is generated from the code and checked in CI. |
| `app/` | Kotlin/Compose Multiplatform: `domain`, `data` (API client, storage, sync), `design`, `presentation` (screens, view models, navigation), `androidApp`, `adminWeb` (Kotlin/Wasm admin view). |
| `design/` | Design tokens, principles and clickable mockups (`mockups.html`). |
| `openspec/` | Specs (`specs/`) and change proposals (`changes/`), managed with [OpenSpec](https://github.com/Fission-AI/OpenSpec). |

## Workflow

Behaviour is described in `openspec/specs`. To change it, propose a change under `openspec/changes/<name>/` (proposal, spec deltas, tasks), implement it, then archive it. Use `openspec list` and `openspec validate --all --strict`.

## API

Run from `api/`:

```sh
cargo run                                 # applies the migrations, then serves on :8080 (TAZZA_BIND to change)
cargo run -q -- openapi > openapi.json    # regenerate the committed spec
cargo fmt --all
cargo clippy --locked --all-targets --workspace -- -D warnings
cargo test --locked --workspace --all-targets --no-fail-fast
```

The server is in two layers that depend inward only: `server/src/http` is the transport (routes, handlers, extractors, request and response types, errors in `error.rs`), and `server/src/application` holds the workflows with their own error types, which never see axum or `StatusCode`. `server/src/auth` has the password and token helpers. A test (`layering.rs`) fails if `application` or `auth` mention the http layer. The `data` crate owns all SQL, see below.

sqlx checks queries at compile time. Set `DATABASE_URL` (for example in `api/.env`) to a database that has the migrations applied, or rely on the offline cache in `api/data/.sqlx`, which is what you get when `DATABASE_URL` is not set. After changing a query or migration, refresh the cache with [sqlx-cli](https://crates.io/crates/sqlx-cli) and commit the `.sqlx/` changes:

```sh
cargo install sqlx-cli --no-default-features --features rustls,postgres
cd data && cargo sqlx prepare       # against a database with the migrations applied
```

### Database tests

Tests that need Postgres are ignored by default. To run them, point `DATABASE_URL` at a disposable server whose user may create databases (each test gets its own), and keep `SQLX_OFFLINE=true` so queries are still checked against the offline cache. CI runs them this way.

```sh
docker run --rm -d --name tazza-test-db -e POSTGRES_PASSWORD=postgres -p 127.0.0.1:55432:5432 postgres:18
export DATABASE_URL=postgres://postgres:postgres@127.0.0.1:55432/postgres SQLX_OFFLINE=true
cargo test --locked --workspace --all-targets --no-fail-fast -- --include-ignored
```

### Configuration

The API reads its configuration from environment variables; a `.env` file works locally.

| Key                    | Default                        | Description                                                              |
|------------------------|--------------------------------|--------------------------------------------------------------------------|
| PGHOST                 | `<unix socket>` or `localhost` | Hostname of the database                                                 |
| PGPORT                 | 5432                           | Port of the database                                                     |
| PGUSER                 | `<platform username>`          | Database username                                                        |
| PGPASSWORD             |                                | Password of the database user                                            |
| PGDATABASE             |                                | Name of the database                                                     |
| PGSSLMODE              | `prefer`                       | TLS mode for the database connection (rustls)                            |
| TAZZA_BIND             | `0.0.0.0:8080`                 | Address to listen on                                                     |
| TAZZA_ADMIN_USERNAME   |                                | Username of the first admin, created while there are no users            |
| TAZZA_ADMIN_PASSWORD   |                                | Password of the first admin                                              |
| RUST_LOG               | `error`                        | Tracing filter                                                           |

## App

```
cd app
./gradlew :androidApp:assembleDebug
./gradlew :adminWeb:wasmJsBrowserDevelopmentRun
./gradlew spotlessApply   # format Kotlin (CI runs spotlessCheck)
./gradlew testAndroidHostTest
```

The app talks to the API through a generated client. The base URL is set per entry point:

- **Android debug** uses `http://10.0.2.2:8080` (the emulator's alias for the host).
- **Android release** needs your own URL, which is not committed: `./gradlew :androidApp:assembleRelease -Ptazza.apiBaseUrl=https://api.example.com`, or set `TAZZA_API_BASE_URL`. Release tasks (`assembleRelease`, `bundleRelease`, `build`, ...) fail at configuration time without one or if it is not https; debug builds, lint and tests do not need it. The app checks again at start-up.
- **Wasm admin view** uses the origin it is served from. On localhost it uses `http://localhost:8080`, and `?api=http://host:port` points it elsewhere (ignored on any other host, so a crafted link cannot capture a password). The API has no CORS configuration yet, so in a browser on another origin, such as the development server, the admin view shows its error state instead of the beans until that is added.

After login the token is kept in an encrypted store on Android (Tink, key in the Android Keystore) and in memory only on Wasm.

Versions live in `app/gradle/libs.versions.toml`.

## Container

```sh
cd api
docker build -f Local.Dockerfile -t tazza-api .
```

Distroless image that runs as a non-root user. It applies the migrations at startup and has a `healthcheck` subcommand instead of curl. Releases (a prebuilt static image published from CI) are not set up yet.
