# Proposal

## Why

The app has two implementations of eleven repositories: one on the API for the admin view, and one on the local store for Android. They differ in where rows are kept, not in what a repository does, so filters and joins exist twice and a new model needs two classes. The version for the browser also supports brews, gear, methods and recipes, which the admin view never uses.

## What Changes

- Each of those repositories has one implementation. Where rows are kept and how edits are sent is behind one interface inside `data`, with a version for Android and one for the browser.
- The version for the browser only has the catalog. The admin view no longer loads the bags of the admin, so its catalog loses the mark "In bags" and the filter for it. The Android app keeps both.
- The browser gets a token store that never holds a token. The one that keeps a token in memory moves to the tests, its only other use.

### Out of scope

- Behaviour of the Android app: what it stores, when it syncs and how edits wait stay the same.
- The repositories for login, photos, shop imports and exports. The offline versions of the first two add to the online ones instead of repeating them.
- The API, the repository interfaces in `domain`, and the view models.
- Keeping data in the browser after the page is closed.
- Saving without waiting for a sync that is running.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `admin-view`: the catalog in the admin view does not show or filter on the user's bags.

## Impact

- App only: `data`, the wiring in `adminWeb`, and `app/AGENTS.md`.
- No new dependency, no change of the stored data and no new sync after the update.
- The admin view makes one request less each time the catalog is shown.
