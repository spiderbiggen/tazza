# Proposal

## Why

The app has to work without the server. For that it needs a way to fetch what changed since it last asked, and to send edits that were made earlier without overwriting later ones.

## What Changes

- `GET /v1/sync` returns the user's rows that changed since the last call, the ids of those that were deleted, and the shared rows that they use.
- The list endpoints accept `updated_since`.
- A write can say when the edit was made. The server refuses it when a later edit is stored.

### Out of scope

- The app side: the cache, the queue and offline photos.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sync`: incremental listing and last write wins are built.

## Impact

- API: a migration that adds a column and a trigger to each table with rows to sync, one new route, and an optional header and query parameter on existing routes. Requests without them work as before.
