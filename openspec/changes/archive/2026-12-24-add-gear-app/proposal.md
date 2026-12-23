# Proposal

## Why

A grinder can be added from the log form, but not seen, corrected or removed afterwards, and moving its burrs can only be recorded with curl. Brewers cannot be added from the app at all.

## What Changes

- Add a Gear screen to the bar at the bottom, with the user's grinders and brewers.
- Add, correct and delete own brewers.
- Correct and delete own grinders, and record that the burrs were moved.

### Out of scope

- Grind ranges per method and a starting point for a grinder, which need recipes and grind references.
- Choosing a brewer when logging a brew, which follows with the other methods.
- Adding grinder or brewer models, and photos of gear.

## Capabilities

### New Capabilities

- `gear-management`: seeing, correcting and deleting own grinders and brewers.

### Modified Capabilities

- `data-entry`: there is a form for a new brewer, and unsaved entries are kept in it too.
- `app-login`: the Gear screen offers a login.

## Impact

- App only: `domain`, `data`, `design` (an icon) and `presentation`. The API already has the endpoints.
