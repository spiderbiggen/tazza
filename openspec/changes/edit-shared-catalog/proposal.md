# Proposal

## Why

The shared catalog can only grow: a mistake such as a double bean cannot be removed, and a grinder or brewer that is not built in cannot be added at all. Finding a bean takes scrolling through all of them.

## What Changes

- Beans, roasters, grinder models and brewer models can be deleted, as long as nothing refers to them.
- Grinder and brewer models can be added and edited, by the same rules as beans.
- A user can no longer edit a roaster or model once someone else uses it. This was built for beans only.
- Beans can be searched by words and filtered by roaster.
- A client can ask who it is logged in as, so it knows which rows can be edited.

### Out of scope

- Merging double rows.
- Screens for any of this, which come next.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `catalog`: deletes, models and search.
- `auth`: who is logged in.

## Impact

- API: a migration with a view and triggers, `data`, `server`, and the generated contract and client.
