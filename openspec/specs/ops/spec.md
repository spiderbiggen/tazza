# Operations Specification

## Purpose
Contract and runtime requirements: OpenAPI, observability, export, backups, deployment.

## Requirements

### Requirement: OpenAPI contract
The API SHALL be JSON REST under `/v1`. The OpenAPI spec MUST be generated from the Rust types and committed as `api/openapi.json`, and CI MUST fail when the committed copy differs. Kotlin client types SHALL be generated from that spec.

#### Scenario: Drift
- **WHEN** a handler changes without regenerating the spec
- **THEN** CI fails

### Requirement: Observability
The API SHALL emit OpenTelemetry traces, metrics and logs over OTLP. Export MUST be off unless the OTLP endpoint environment variable is set. A health route SHALL remain.

#### Scenario: Unset endpoint
- **WHEN** no OTLP endpoint is configured
- **THEN** nothing is exported

### Requirement: Export
`GET /v1/export` SHALL return all of a user's data as one JSON document, and `GET /v1/export/brews.csv` the brew log as CSV.

#### Scenario: CSV export
- **WHEN** a user requests the CSV
- **THEN** every non-deleted brew is included

### Requirement: Backups
A nightly encrypted copy of the Postgres dump and the images directory SHALL go off the home server, and a restore MUST be tested once before it is relied on. This comes before other hosting work.

#### Scenario: Restore test
- **WHEN** the backup is first set up
- **THEN** a restore is performed and verified

### Requirement: Deployment
The API SHALL ship as one distroless, non-root container with a read-only filesystem, behind Traefik and a Cloudflare Tunnel. It MUST provide a `healthcheck` subcommand and run migrations at startup, and SHOULD use only pure-Rust or statically linked native dependencies.

#### Scenario: Healthcheck
- **WHEN** the container healthcheck runs
- **THEN** the binary checks itself without a shell

### Requirement: Database and migrations
The API SHALL store data in Postgres, configured by `DATABASE_URL`, and apply the embedded SQL migrations at startup before serving. The `openapi` and `healthcheck` subcommands MUST NOT need a database.

#### Scenario: Fresh database
- **WHEN** the API starts against an empty database
- **THEN** the migrations are applied and the API serves requests
