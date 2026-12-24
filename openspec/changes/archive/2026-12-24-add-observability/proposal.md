# Proposal

## Why

When something is slow or fails on the server, only its error log tells about it. Traces, metrics and logs in one place show which request and which query it was.

## What Changes

- The API sends traces, metrics and logs with OpenTelemetry (OTLP over HTTP) when an endpoint is configured. Without one nothing is sent.
- Each request has a trace with the workflow and the queries in it, and counts in a histogram of durations by route and status.

### Out of scope

- A backend to look at them. Any that takes OTLP works.
- Telemetry of the app.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `ops`: the observability is built.

## Impact

- API: the OpenTelemetry crates, and a layer around the routes. New settings in `README.md`, all with their standard names.
