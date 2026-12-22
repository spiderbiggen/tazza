# Proposal

## Why

The brew log is the data that cannot be recreated and the input for grind nudges, but there is nowhere to store a brew. With an API for it, brews can be logged by hand right away, while the app's form follows in `add-brew-logging`.

## What Changes

- Add built-in brew methods and grinder models to the shared catalog, readable without a token. The first grinder model is the Sage the Smart Grinder Pro.
- Grinder models record which way is finer and the other brand names a machine is sold under.
- Add a user's own grinders: list, add and edit, including when it was last calibrated.
- Add brews: create, replace and list, with filters.
- Settle the brew fields. Bean, grinder, method, grind setting and dose are required, and everything else is optional. Add water in, which the `brews` spec left out.
- Specify which dial a nudge moves on a grinder with a coarse and a fine dial. Nudges themselves stay planned.

### Out of scope

- Anything in the app. The login, log form and history are in `add-brew-logging`.
- Bags, brewers, recipes, grind references, recommendations and nudges.
- Adding or editing grinder models and methods.
- Deleting brews and grinders.
- Sync.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `brews`: required and optional fields are settled, and logging and filtering are built.
- `gear`: grinder models gain a finer direction and aliases; grinder units are built in the API, with checks on grind settings.
- `catalog`: built-in grinder models and methods are readable.
- `recommendation`: which way and which dial a nudge moves (planned).

## Impact

- Depends on `write-with-put`.
- API: a migration with four tables and seed data, queries and the `.sqlx` cache, endpoints under `/v1/methods`, `/v1/grinders`, `/v1/me/grinders` and `/v1/brews`, and `openapi.json`. Nothing existing changes.
- Docs: `README.md`, with the requests to add a bean, a grinder and a brew by hand.
- Operations: the database starts to hold data that cannot be recreated, and the backups required by `ops` do not exist yet.
