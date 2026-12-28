# Design

## Context

See `proposal.md` for why. What shapes the approach:

- Every read is `suspend () -> Either<DomainError, T>`, so it has one answer. `OfflineRows.personal` syncs before it reads the store, and `shared` and `sharedRow` call the API before they do.
- `Synchronizer` holds a mutex during its requests. `LocalStore.transaction` is only held while it reads or writes.
- A sync brings the user's rows, all built-in methods and recipes, and only those shared rows that the user's rows refer to. That the store has beans therefore does not mean that it has the catalog.
- The browser uses the `Api*` repositories, without a store.
- This replaces two decisions of the archived `add-offline-app`: "The user's own rows are read from the device" (after a sync) and "The catalog is read from the server first".

## Goals / Non-Goals

**Goals:**

- One way to read, for Android and the browser, so use cases and view models do not know which they are on.
- The store is the only source of what screens show on Android.

**Non-Goals:**

- Smaller queries. Filtering and joining stay in memory.
- Fewer requests. Showing a screen asks the server as often as now.

## Decisions

### Reading gives a flow, and refreshing is a separate step

Repositories get functions such as `bags(beanId): Flow<Stored<List<Bag>>>`, which never fail and never use the network. `Stored` has the value and `isComplete`: whether everything was loaded at least once. A `Refresher` in `domain` has `suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError>`, with a part for each kind of data. On Android those of the user are all done by one sync; the browser loads only the lists it is asked for. An empty map means that all went well. A single bean or roaster is refreshed by its id.

Alternatives:

- *A flow that emits an `Either` twice, first from the store and then from the server.* It mixes data and errors, so an error replaces the data, and a retry has to start the flow again.
- *A second function that only reads the cache, called before the current one.* Smaller, but every view model has to join the two, and a change elsewhere does not reach the screen.

### Use cases combine flows

`GetHome`, `GetBags`, `GetCatalog` and the others become `fun interface`s whose `operator fun invoke` returns a `Flow`, named `Observe…`. The joins themselves stay, as pure functions on the values. The names of a roaster or a tag that are missing are left out, as now.

Separate flows can be seen halfway through a sync, for example a bag before its bean. The joins already leave out what they cannot find, and the next value follows at once.

### View models keep the data and the outcome of the refresh apart

A view model has the stored value from the use case and a `RefreshStatus` (running, or finished with the parts that failed). What to show follows from both, so this rule is in one shared function, `toShow`. It gives the mapper use cases the data, an error, or null while loading, as they had before:

1. The login was rejected and the screen has the user's own rows: the error.
2. The data is complete: the content.
3. The refresh runs: loading.
4. The refresh failed: what there is, or the error when there is nothing. Only the catalog and a bean show a part; the screens with the user's own rows need all of it, because a missing row would look like it does not exist.

`onShown` starts the refresh, where it now starts the load. UI states and screens do not change.

The first state is still loading, until the store has been read. The shared loading indicator therefore only appears after 300 ms, so that it does not flash when a screen with stored data opens.

### Whether a kind is complete is stored with it

`replaceAll` of a shared kind also sets a value `loaded:<kind>` in the same transaction. For the user's own rows it is the existing `has_synced`, which also covers the built-in methods and recipes. These are rows in the existing table for values, so there is no migration. After the update the catalog shows a loading indicator once more, because the value is not there yet.

Home and the bags do not need the whole catalog, only the beans that their rows refer to, and a sync brings those. They ignore `isComplete` of the beans.

### The store tells when it changed

`LocalStore` gets `observe(read)`, which runs `read` in a transaction and again after each change. In Room it uses `invalidationTracker.createFlow` on the tables for rows and values, on a reader connection. `useWriterConnection` already refreshes the tracker, so the transactions stay as they are. Room only knows which table changed, so each flow reads again after every change. `conflate` and `distinctUntilChanged` keep that from reaching the screens.

Observing never takes the mutex of `Synchronizer`, or it would wait for the network again.

### Rows are only given to their owner

A flow of the user's own rows combines the store with the login of the device, and has nothing while `StoreOwner` does not recognise that login. `TokenStore` therefore gets a flow of its token. Without this, another user could see the rows of the first until the server has told who they are.

### A list that is older than an edit is not stored

A refresh of the catalog now runs while the user works. A list that was requested before an edit and arrives after it would remove the new row. `Synchronizer` counts the edits of each shared kind. When the count changed during the request, the list is dropped and requested again.

### Rows that cannot be read

When another version of the app stored them, the flow counts as not complete, the rows and the cursor are removed as now, and a sync is started that does not use the shared result of the last 2 seconds.

### Forms follow until they are touched

A form keeps the values it started from. While the entered values are equal to those, a newer row starts it again. After that only the choices follow. What was entered is still kept in `SavedStateHandle`, together with the values it started from.

The alternative is to wait for the server before a form for an existing row opens. That is safer for edits on two devices, but brings back the loading indicator where the user is about to type.

### The browser remembers what it loaded

The `Api*` repositories keep the last loaded list in a `MutableStateFlow`, which `refresh` fills and a logout empties. It is gone when the page closes. This includes those for the user's own rows: the admin view offers no bags or gear, but its catalog uses the same view model as the Android app, which also reads the bags.

### No announcements of changes

Edits are applied to the store, so the flows pass them on, and `CatalogChanges` is removed. A shop import changes rows on the server only, so its repository refreshes the beans and roasters afterwards. In the browser an edit does the same for its kind.

## Risks / Trade-offs

- [Home may recommend something else a moment after it was shown, when a brew was logged on another device] → What the user chose is kept. What they did not choose follows the latest brew, as it does now on each return to Home.
- [A form that was changed before the refresh is done overwrites a newer edit of another device] → It is a short time, and the last write wins as specified. Untouched forms follow.
- [Old data looks current when the server cannot be reached] → This is already so today. A notice can be a later change.
- [Every change reads and decodes whole kinds again, for each flow] → A user has a few thousand rows at most, and reading runs off the main thread. Measured with 2,000 brews in a debug build on the emulator: 45 to 70 ms, 43 to 59 ms after a change, and about 200 ms for the first read after the app started. Sharing the decoded rows between flows would not make that first read faster, because a screen reads each kind once, so they are not shared.
- [The change touches every repository and view model] → The old functions stay next to the new ones until the last screen has moved, so each group of tasks can be its own pull request.

## Migration Plan

One pull request. An older version of the app can still read the store: it ignores the new values.
