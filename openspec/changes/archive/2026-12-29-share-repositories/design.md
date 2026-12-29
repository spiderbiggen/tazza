# Design

## Context

See `proposal.md` for the reason. What shapes the approach:

- `dataModule` binds the `Api*` repositories, and `offlineModule` replaces most of them on Android. `browserModule` replaces the token store and the login.
- `RowKind` already has the name, serializer, id and path of each type of row, and `EditSender` can send an edit of any kind with it.
- The Android repositories choose between `StoredRows.personal`, `shared` and `builtIn`, which differ in when the rows are complete and whether they belong to a user.
- The browser logs in with a cookie, so it has no token that says whose rows it has.
- The admin view asks for beans, roasters, grinder and brewer models, flavour tags and origins, and for bags only because `CatalogViewModel` does.

## Goals / Non-Goals

**Goals:**
- One class for each repository, and one place for each difference between Android and the browser.
- A new model needs a `RowKind` and one repository.

**Non-Goals:**
- One mechanism for both platforms. The browser does not get a sync or a queue.
- Fewer lines in `Synchronizer` or `OfflineRows`.

## Decisions

### The difference is behind `RowSource`

```kotlin
internal interface RowSource {
    /** The rows of this [kind] as they are now, and each time they change. */
    fun <T> rows(kind: RowKind<T>): Flow<Stored<List<T>>>

    /** Replaces a row by sending this [body], the JSON of its fields. */
    suspend fun put(kind: RowKind<*>, id: String, body: String): Either<DomainError, Unit>

    suspend fun delete(kind: RowKind<*>, id: String): Either<DomainError, Unit>
}
```

An extension of `put` takes a serializer and the fields, as `OfflineRows.put` does now. The repositories are the current `Offline*` ones, named `Stored*` and moved to `repositories`, because those already sort, filter and map rows of the API. The `Api*` versions of them go away.

*Alternative:* a shared base class for each pair. That keeps two classes for each model.

*Alternative:* run the sync in the browser on a store in memory. That shares more, but `StoreOwner` and `Synchronizer` need a token to tell whose rows they have, a sync brings all of the admin's own data, and an edit that waits is lost when the page closes.

### `RowKind` says whose rows they are

The `RowOwner` of a kind is `User`, `Everyone` or `App`. `StoredRows` picks the current function for it, so repositories cannot choose the wrong one. `isShared` now also decides whether a delete can wait; that follows from the same value. The names of the kinds stay the same, because they are in the store of each device.

### The browser keeps the catalog in memory

`CatalogMemory` implements `RowSource` and `Refresher`. It replaces `RememberedData` and uses `Remembered`, which already ignores an answer that is older than one it has. It knows how to list beans, roasters, grinder and brewer models, flavour tags and origins.

- An edit is sent with `RowSender`, which holds the request that was in `EditSender`, without the time of the edit. Afterwards the list of that kind is loaded again, as now.
- Rows of other kinds are empty and never complete, and a refresh skips them without a failure. The catalog screen already leaves out the mark and the filter when the bags are not known, so it needs no code for the admin view.
- An edit of another kind fails with an error. No screen of the admin view can make one, so this only shows a mistake in the code.

*Alternative:* keep supporting every kind. Then grind settings need a request for each grinder, for screens that do not exist.

### Each platform binds its own source

`dataModule` has the API, the repositories and what both share. `offlineModule` and `browserModule` each bind a `RowSource`, a `Refresher`, an `OfflineEditsRepository`, an `AuthRepository` and an `ImageRepository`. An entry point loads `dataModule` and one of the two. Forgetting that fails on the first screen, because Koin finds no source, instead of giving an app that silently works online only.

### The browser has no token

`NoTokenStore` in `data` gives no token, and ignores one that is saved, because `BrowserAuthRepository` never saves any. `InMemoryTokenStore` moves to `commonTest`.

*Alternative:* an HTTP client without the plugin that adds the token. That needs a second way to make the client, for one header that is already left out without a token.

### Tests follow the source

Tests of brews, bags, gear, methods and recipes run on the Android source with `FakeServer`. One set of tests for the catalog runs on both sources: reading, order, saving, deleting, and an error of the server.

## Risks / Trade-offs

- [Moving code that Android reads and writes with can change its behaviour] → The checks in `SynchronizerTest`, `OfflineFlowsTest` and `OfflineRepositoriesTest` stay as they are; only names and set-up change.
- [The admin view sorts names itself, so names with accents can be in another place than the database puts them] → Accepted. It is the order that the Android app has.
- [Tests on the API for personal rows go away with the code] → Before removing one, see that the Android tests cover the same mapping, and move it when they do not.

## Migration Plan

Two pull requests, merged as one stack: the shared repositories (groups 1 to 3 in `tasks.md`), then the token store (group 4). Nothing on the device changes, so an older version of the app can still read the store.
