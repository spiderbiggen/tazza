# Proposal

## Why

The app makes the ids of the rows it creates, so repeating a request after a lost response should be safe. With `POST` the repeat is a 409 that looks like a real conflict. The app creates nothing yet, so this is the cheapest moment to settle one rule for writing, before brews and grinders are added.

## What Changes

- **BREAKING** `PUT /v1/beans/{id}` and `PUT /v1/roasters/{id}` create the row or replace it as a whole. `POST /v1/beans` and `POST /v1/roasters` are removed. No released client uses these.
- Roasters can be edited, by their creator or an admin, like beans.
- The same rule applies to every later resource whose id the client makes.

### Out of scope

- New resources. Methods, grinders and brews follow in `add-brew-api`.
- Deleting beans and roasters, and blocking edits once another user's bag references a row.
- Settling conflicts between devices with `updated_at`, which belongs to sync.
- App changes. The app only reads beans and roasters.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `ops`: one rule for writing rows with client-made ids.
- `catalog`: roasters can be edited, and a scenario uses the removed `POST /v1/beans`.
- `auth`: a scenario uses the removed `POST /v1/beans`.

## Impact

- API: handlers, workflows and queries of beans and roasters, the `.sqlx` cache and `openapi.json`. No migration.
- App: the generated client changes, but nothing calls the changed endpoints.
- Docs: `api/AGENTS.md`.
