# Spec Delta

## ADDED Requirements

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
