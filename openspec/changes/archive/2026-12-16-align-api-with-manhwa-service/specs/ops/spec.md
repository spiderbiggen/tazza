## MODIFIED Requirements

### Requirement: Database and migrations
The API SHALL store data in Postgres, configured by the libpq environment variables (`PGHOST`, `PGPORT`, `PGUSER`, `PGPASSWORD`, `PGDATABASE`, `PGSSLMODE`), and apply the embedded SQL migrations at startup before serving. The `openapi` and `healthcheck` subcommands MUST NOT need a database. All SQL SHALL live in one crate and be checked against the schema at compile time.

#### Scenario: Fresh database
- **WHEN** the API starts against an empty database
- **THEN** the system applies the migrations and serves requests

### Requirement: Deployment
The API SHALL ship as one distroless, non-root container with a read-only filesystem, behind Traefik and a Cloudflare Tunnel. It MUST provide a `healthcheck` subcommand and run migrations at startup, and SHOULD use only pure-Rust or statically linked native dependencies.

Status: partial. The distroless image (`Local.Dockerfile`, built from source for amd64 and arm64), the `healthcheck` subcommand and startup migrations exist; the prebuilt release image, the read-only filesystem and the Traefik and Cloudflare Tunnel setup do not.

#### Scenario: Healthcheck
- **WHEN** the container healthcheck runs
- **THEN** the binary checks itself without a shell
