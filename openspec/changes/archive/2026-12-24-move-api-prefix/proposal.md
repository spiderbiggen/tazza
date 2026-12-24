# Proposal

## Why

The API and the admin view share one host. With the API below `/v1/`, a proxy needs a rule for each version of it, and a file of the admin view could get the same path.

## What Changes

- **BREAKING**: every endpoint moves from `/v1/` to `/api/v1/`. A proxy needs one rule, for `/api/`.
- The old paths are gone. The app and the API are released together, and an app of an earlier release has to be updated with the server.

## Capabilities

### Modified Capabilities

- `app-api-client`: the paths.
- `auth`: the paths.
- `brews`: the paths.
- `catalog`: the paths.
- `gear`: the paths.
- `images`: the paths.
- `ops`: the paths.
- `recipes`: the paths.
- `sync`: the paths.

## Impact

- API, its OpenAPI document and the app. The base URL that the app is built with stays the same.
- The proxy of the server needs another rule at the same time, and so does a rate limit on `/v1/`.
