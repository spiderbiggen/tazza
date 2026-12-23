# Proposal

## Why

A method says how someone brews; a brewer is the device they do it with. Without it, the app cannot tell a recipe for a Bambino Plus, whose temperature nobody knows, from one for a machine that can be set to 93 °C. Someone who sells a grinder also has no way to take it off their list.

## What Changes

- Add shared brewer models, with a type and how far they control the water temperature, and ship some common ones.
- List, add, replace and delete own brewers.
- Let a brew name the brewer it was made with.
- Delete own grinders.

### Out of scope

- Adding or editing brewer and grinder models. They follow with the other catalog edits.
- Recipes for a brewer, and preferring them.
- Screens for brewers. They follow in the next change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `gear`: brewer models and own brewers are built, and own grinders can be deleted.
- `brews`: a brew can refer to a brewer.
- `catalog`: brewer models can be read without a token and some are built in.

## Impact

- API: `brewer` and `user_brewer` tables, `GET /v1/brewers`, `/v1/me/brewers`, `DELETE /v1/me/grinders/{id}`, `user_brewer_id` on brews. `api/openapi.json` changes.
- App: only the generated client changes.
