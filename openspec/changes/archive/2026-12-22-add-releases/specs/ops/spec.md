# Spec Delta

## MODIFIED Requirements

### Requirement: Deployment
The API SHALL ship as one distroless, non-root container with a read-only filesystem, behind Traefik and a Cloudflare Tunnel. It MUST provide a `healthcheck` subcommand and run migrations at startup, and SHOULD use only pure-Rust or statically linked native dependencies.

Status: partial. Missing: read-only filesystem, Traefik and tunnel setup.

#### Scenario: Healthcheck
- **WHEN** the container healthcheck runs
- **THEN** the binary checks itself without a shell
