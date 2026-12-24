# Operations Specification

## Purpose
Contract and runtime requirements: OpenAPI, observability, export, deployment.

## Requirements

### Requirement: OpenAPI contract
The API SHALL be JSON REST under `/api/v1`. The OpenAPI spec MUST be generated from the Rust types and committed as `api/openapi.json`, and CI MUST fail when the committed copy differs. Kotlin client types SHALL be generated from that spec.

#### Scenario: Drift
- **WHEN** a handler changes without regenerating the spec
- **THEN** CI fails

#### Scenario: One rule in a proxy
- **WHEN** a proxy sends all paths below `/api/` to the API
- **THEN** every endpoint can be reached, and the rest of the host is free for the admin view

### Requirement: Observability
The API SHALL emit OpenTelemetry traces, metrics and logs over OTLP. Export MUST be off unless the OTLP endpoint environment variable is set. Requests SHALL be recorded by method, route and status, and MUST NOT carry tokens, request bodies or full addresses. A health route SHALL remain, and SHALL NOT be recorded.

#### Scenario: Unset endpoint
- **WHEN** no OTLP endpoint is configured
- **THEN** nothing is exported

#### Scenario: Slow request
- **WHEN** an endpoint is configured and a request is slow
- **THEN** its trace shows how long the workflow and each query took

#### Scenario: Search
- **WHEN** a client requests `/api/v1/origins?q=yirga`
- **THEN** the trace is named `GET /api/v1/origins` and does not have the text

#### Scenario: Collector away
- **WHEN** the endpoint cannot be reached
- **THEN** requests are answered as usual, and the log says that the export failed

### Requirement: Export
`GET /api/v1/export` SHALL return all of a user's data as one JSON document, with the shared rows it refers to, and `GET /api/v1/export/brews.csv` the brew log as CSV, with names instead of ids. `GET /api/v1/export/images.zip` SHALL return the photos that the user uploaded or that the exported beans and roasters show, named by id. All need a login. A text in the CSV that a spreadsheet would run as a formula MUST be made harmless.

#### Scenario: CSV export
- **WHEN** a user requests the CSV
- **THEN** every non-deleted brew is included

#### Scenario: Deleted grinder
- **WHEN** a brew was made with a grinder that the user deleted since
- **THEN** the CSV still has the name of the grinder

#### Scenario: Formula in a shared name
- **WHEN** a bean is named `=1+1`
- **THEN** a spreadsheet shows that text and does not calculate it

#### Scenario: Someone else's data
- **WHEN** a user requests an export
- **THEN** it has no bags, brews, gear, recipes or methods of other users, except shared recipes they brewed with

### Requirement: Deployment
The API SHALL ship as one distroless, non-root container that works with a read-only filesystem and behind a reverse proxy. It MUST provide a `healthcheck` subcommand and run migrations at startup, and SHOULD use only pure-Rust or statically linked native dependencies.

#### Scenario: Healthcheck
- **WHEN** the container healthcheck runs
- **THEN** the binary checks itself without a shell

#### Scenario: Read-only filesystem
- **WHEN** the container runs with a read-only filesystem and a volume for the photos
- **THEN** the API starts and serves requests

### Requirement: Health route
The API SHALL expose `GET /api/v1/health` without a token, returning `{"status":"ok"}` while the service is running.

#### Scenario: Healthy service
- **WHEN** an anonymous client requests `GET /api/v1/health`
- **THEN** the system responds 200 with `{"status":"ok"}`

### Requirement: Database and migrations
The API SHALL store data in Postgres, configured by the libpq environment variables (`PGHOST`, `PGPORT`, `PGUSER`, `PGPASSWORD`, `PGDATABASE`, `PGSSLMODE`), and apply the embedded SQL migrations at startup before serving. The `openapi` and `healthcheck` subcommands MUST NOT need a database. All SQL SHALL live in one crate and be checked against the schema at compile time.

#### Scenario: Fresh database
- **WHEN** the API starts against an empty database
- **THEN** the system applies the migrations and serves requests

### Requirement: Writing rows with client-made ids
Rows whose id the client makes SHALL be written with `PUT /api/v1/<resource>/{id}`, which creates the row (201) or replaces it as a whole (200). `POST` SHALL be used only where the server makes the id. A deleted row MUST NOT be revived and responds 404.

#### Scenario: New id
- **WHEN** a client sends a roaster with an id that does not exist
- **THEN** the system creates it and responds 201

#### Scenario: Repeated request
- **WHEN** a client sends the same request twice
- **THEN** one row exists, and the second response is 200 with the same content

#### Scenario: Field left out
- **WHEN** a client replaces a bean and leaves out its barcode
- **THEN** the bean no longer has a barcode

#### Scenario: Deleted row
- **WHEN** a client sends a row with the id of a deleted one
- **THEN** the system responds 404 and the row stays deleted

### Requirement: Trace of the caller
A request that names its trace in a valid `traceparent` header SHALL continue that trace. Other tracing headers of the caller, which can have any text, MUST NOT be recorded.

#### Scenario: Proxy with tracing
- **WHEN** a proxy sends a request with a valid `traceparent`
- **THEN** the span of the request is in the trace of the proxy, below its span

#### Scenario: Invalid header
- **WHEN** the header is not valid
- **THEN** the request is answered as usual and starts a trace of its own

### Requirement: Last telemetry
When the server stops, it SHALL send the traces, metrics and logs that are left at the same time.

#### Scenario: Collector away
- **WHEN** the server stops while the endpoint cannot be reached
- **THEN** it waits once for the time limit of a signal, not once for each of the three
