# Proposal

## Why

The specs ask for a nightly backup and name the proxy and tunnel in front of the API. Those belong to the server that runs Tazza, not to this repository. What is missing here is what somebody who runs it has to know.

## What Changes

- The requirement for backups goes, which was never built.
- The API has to work behind any proxy, not a certain one.
- `README.md` says what a server has to do.

### Out of scope

- Compose files, backup scripts and proxy settings. They are kept with the server.

## Capabilities

### Modified Capabilities

- `ops`: only what the API itself does.

## Impact

- Documentation only.
