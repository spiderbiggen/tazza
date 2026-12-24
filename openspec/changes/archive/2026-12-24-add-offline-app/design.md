# Design

## Context

Everything that is derived from the user's data is computed in `domain`, from what the repositories return. When the repositories work without the server, the screens do too.

## Decisions

### A store of rows as the API sends them

The store has a table with a kind, an id and the row as JSON, a table with the edits that wait, and a few values such as the cursor. It is small, needs no mapping of its own, and a new field in the API needs no migration. A user has a few thousand rows at most, so filtering and sorting in memory is fast enough. When an app version cannot read a row, it fetches everything again.

It uses Room 3 with the SQLite of Android itself. Room checks the queries when the app is built, and keeps the schemas that later migrations are tested with.

### The user's own rows are read from the device

Each read first sends the edits that wait and asks for the changes, and then reads the store. When the server cannot be reached and the device has synced before, the store is what the user sees. Several reads of one screen share a sync.

### The catalog is read from the server first

It is shared, so what others changed matters, and it is not part of the sync as a whole. The last list that was loaded is kept for when the server cannot be reached.

### Edits go to the server at once when that is possible

The user then hears at once that something is wrong with it. Only when the server cannot be reached is the edit stored to send later. Edits are sent in the order in which they were made, because a bean may refer to a roaster that was added just before.

Deleting a shared row is not stored: only the server knows whether someone uses it.

### A refused edit is dropped and everything is fetched again

An edit is refused when a later one is stored, when the row is deleted or when the user may not make it any more. The device then has a row that is not on the server. Fetching everything is the simplest way that is always right, and it is rare.

### Another user

The store belongs to one user. A new login asks the server who it is, and clears the store when that is someone else. The same user keeps the edits that wait, so an expired login loses nothing. Logging out sends what waits, if it can, and clears the store.

### Only on Android

`offlineModule` replaces repositories of `dataModule`. The browser does not load it, so it needs no store there and keeps nothing.
