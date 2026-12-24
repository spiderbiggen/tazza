# Spec Delta

## MODIFIED Requirements

### Requirement: Deployment
The API SHALL ship as one distroless, non-root container that works with a read-only filesystem and behind a reverse proxy. It MUST provide a `healthcheck` subcommand and run migrations at startup, and SHOULD use only pure-Rust or statically linked native dependencies.

#### Scenario: Healthcheck
- **WHEN** the container healthcheck runs
- **THEN** the binary checks itself without a shell

#### Scenario: Read-only filesystem
- **WHEN** the container runs with a read-only filesystem and a volume for the photos
- **THEN** the API starts and serves requests

## REMOVED Requirements

### Requirement: Backups
**Reason**: Backups are up to the server that runs Tazza.
**Migration**: `README.md` says what has to be in a backup.
