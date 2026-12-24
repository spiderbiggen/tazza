# Proposal

## Why

When the collector cannot be reached, stopping can take 15 seconds: 5 for the traces, then 5 for the metrics and 5 for the logs. Docker kills a container after 10. And a proxy that records traces gets one of its own for each request, apart from that of the API.

## What Changes

- Stopping sends the last traces, metrics and logs at the same time.
- A request with a `traceparent` header continues that trace.
- `README.md` shows how to set the login of the collector and the name of the environment.

## Capabilities

### Modified Capabilities

- `ops`: how traces start, and how the export stops.

## Impact

- API only. Nothing changes while the export is off.
