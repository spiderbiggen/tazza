# Proposal

## Why

The Android app keeps the user's rows and the catalog on the device, but only reads them once the server has answered or failed. Every cold start and every newly opened screen therefore shows a loading indicator for as long as the slowest request takes, and up to the connect timeout of 5 seconds when the server cannot be reached.

## What Changes

- On Android, screens show what the device has at once, and update in place when the server has something newer.
- The loading indicator is only shown while the device does not have the data yet, such as after the first login.
- A refresh that fails leaves what is shown in place, except when the server rejects the login: then the screen says so, as it does now.
- Forms start from what the device has. They take over newer values until the user changes something.
- Repositories give a `Flow` of what is stored, and asking the server is a separate step.

### Out of scope

- A sign that a refresh is running, that it failed, or how old the data is. The app does not say this today either.
- Pull to refresh, and refreshing on a timer or by a push from the server.
- Keeping data in the browser. The admin view still asks the server first and keeps nothing after the page is closed.
- The API, and how edits wait and are sent.
- Telling the server which version an edit was based on. The last write still wins.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sync`: stored rows are shown before the server answers, what a failed refresh does, and how forms deal with newer values.
- `catalog-browsing`: the loading indicator and errors only appear when the device does not have the catalog.
- `bean-browsing`: the same for beans, and what happens to a stored bean that no longer exists.

## Impact

- App only: `domain` (repository interfaces and the use cases that load data), `data` (`LocalStore`, `OfflineRows`, `Synchronizer`, all repositories) and `presentation` (view models and their mappers). Screens keep their UI states.
- `CatalogChanges` goes away: a change in the store reaches the screens by itself.
- No new dependency, no change of the database schema and no change of the API.
- `app/AGENTS.md` describes the new way to read data.
