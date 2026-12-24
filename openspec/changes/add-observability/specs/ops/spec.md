# Spec Delta

## MODIFIED Requirements

### Requirement: Observability
The API SHALL emit OpenTelemetry traces, metrics and logs over OTLP. Export MUST be off unless the OTLP endpoint environment variable is set. Requests SHALL be recorded by method, route and status, and MUST NOT carry tokens, request bodies or full addresses. A health route SHALL remain, and SHALL NOT be recorded.

#### Scenario: Unset endpoint
- **WHEN** no OTLP endpoint is configured
- **THEN** nothing is exported

#### Scenario: Slow request
- **WHEN** an endpoint is configured and a request is slow
- **THEN** its trace shows how long the workflow and each query took

#### Scenario: Search
- **WHEN** a client requests `/v1/origins?q=yirga`
- **THEN** the trace is named `GET /v1/origins` and does not have the text

#### Scenario: Collector away
- **WHEN** the endpoint cannot be reached
- **THEN** requests are answered as usual, and the log says that the export failed
