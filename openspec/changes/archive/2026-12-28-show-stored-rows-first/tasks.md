# Tasks

Each group ends with `./gradlew spotlessApply detekt testAndroidHostTest` passing, and is one pull request.

## 1. Observing the store

- [x] 1.1 Add `observe` to `LocalStore`, `RoomLocalStore` and `InMemoryLocalStore`; verify in `LocalStoreTest` and `RoomLocalStoreTest` that it emits after a transaction, not after one that failed, and not when the result is equal
- [x] 1.2 Add a flow of the token to `TokenStore` and its implementations; verify with tests for login, logout and an unreadable file
- [x] 1.3 Measure reading 2,000 brews through `observe` on the emulator and write the result in `design.md`; share the decoded rows per kind if it takes more than 100 ms

## 2. Repositories

- [x] 2.1 Add `Stored`, `DataPart` and `Refresher` to `domain`, and the flows to the repository interfaces next to the current functions; verify that all modules compile
- [x] 2.2 Store `loaded:<kind>` in `replaceAll`; verify with a test that beans from a sync alone do not count as the whole catalog
- [x] 2.3 Give the offline repositories their flows; verify with `FakeServer` that stored rows arrive while a request hangs, and that nothing is given to another user or after a logout
- [x] 2.4 Implement `Refresher` on `Synchronizer`; verify with tests that a list older than an edit is requested again, that a 404 removes a stored bean, and that unreadable rows are fetched again
- [x] 2.5 Give the `Api*` repositories a remembered list; verify with tests that an edit and an import refresh it, and that a logout empties it

## 3. Use cases

- [x] 3.1 Add `Observe…` versions of `GetBeans`, `GetGear`, `GetBags`, `GetBagDetail`, `GetHome` and `GetRecipeBook`; verify by moving their tests and adding one for a bag whose bean is not there yet
- [x] 3.2 Do the same for `GetCatalog`, `GetBeanDetail`, `GetBeanBrews` and `GetBrewStart`; verify by moving their tests

## 4. Screens that show data

- [x] 4.1 Add `RefreshStatus` and the shared rule for what to show; verify with a test for each of its four cases, and for complete data without rows
- [x] 4.2 Move Home, the bags, a bag, the gear and the recipes to it; verify in their view model tests that stored data shows while the refresh hangs and stays when it fails, that a rejected login shows, and that a choice on Home stays
- [x] 4.3 Move the catalog, a bean, a brew and the choice of a bean to it; verify the scenarios of the `catalog-browsing` and `bean-browsing` deltas in their view model tests
- [x] 4.4 Check the admin view in a browser: load, edit, import and log out

## 5. Forms

- [x] 5.1 Let the forms for bags, brews and grind settings follow the store until they are touched; verify the scenarios of "Forms on stored data", also after the process ended
- [x] 5.2 Do the same for beans, catalog rows, gear, recipes and methods; verify with a test for an untouched and a touched form of each
- [x] 5.3 Replace the loading of an added grinder in the log form by the flow; verify that the existing tests for it pass

## 6. Clean up

- [x] 6.1 Remove the old read functions, the `Get…` use cases they served and `CatalogChanges`; verify that the Android and Wasm builds pass
- [x] 6.2 Describe the flows, `Refresher` and `Observe…` use cases in `app/AGENTS.md`; verify that it no longer mentions what was removed

## 7. Integration checks

- [x] 7.1 Try it on the emulator with a slow, a stopped and a working server: a cold start, a first login, another user, an expired login and an edit during a refresh
- [x] 7.2 Run `openspec validate --all --strict`

## Workflow follow-up

- Archive the change once the last pull request is approved.
