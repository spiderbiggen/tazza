## ADDED Requirements

### Requirement: Database and migrations
The API SHALL store data in Postgres, configured by `DATABASE_URL`, and apply the embedded SQL migrations at startup before serving. The `openapi` and `healthcheck` subcommands MUST NOT need a database.

#### Scenario: Fresh database
- **WHEN** the API starts against an empty database
- **THEN** the migrations are applied and the API serves requests
