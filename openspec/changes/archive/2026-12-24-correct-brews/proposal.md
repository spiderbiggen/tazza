# Proposal

## Why

A brew cannot be changed after it is logged. A wrong rating or grind setting then steers every later suggestion. The design also has an endpoint to delete a brew, which is not built.

## What Changes

- A brew in the history opens the log form with its values, to correct or delete it.
- `DELETE /v1/brews/{id}`.
- A brew keeps a recipe that was deleted since, when it is corrected.

## Capabilities

### Modified Capabilities

- `brews`: deleting, and the recipe of a corrected brew.
- `brew-logging`: correcting and deleting a brew.

## Impact

- API: one endpoint, and one check that looks at the stored brew.
- App: the log form, the history on the screens of a bean and a bag, and `BrewRepository.deleteBrew`.
