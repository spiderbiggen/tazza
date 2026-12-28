# Tasks

Each group ends with `./gradlew spotlessApply detekt testAndroidHostTest` passing. Groups 1 to 3 are one pull request and group 4 is the next one in the stack.

## 1. One source of rows on Android

- [x] 1.1 Let `RowKind` say whether rows are personal, shared or built in, and let `StoredRows` and `OfflineRows` use that; verify that `SynchronizerTest`, `OfflineFlowsTest` and `OfflineRepositoriesTest` pass with the same checks
- [x] 1.2 Add `RowSource` and implement it on `StoredRows` and `OfflineRows`; verify with a test that a write and a delete of a personal and a shared row still wait or fail as before
- [x] 1.3 Move the eleven `Offline*` repositories to `repositories` as `Stored*`, reading and writing through `RowSource`; verify that the tests on `FakeServer` pass

## 2. The catalog in memory for the browser

- [x] 2.1 Split the request in `EditSender` from the edit that waits, so it can be sent without a time; verify in a test that the browser sends no `Edited-At` and that Android still does
- [x] 2.2 Add `CatalogMemory` as `RowSource` and `Refresher`; verify with tests that an edit and an import load the list again, that an older answer never replaces a newer one, that a 404 removes a bean, and that a logout empties it
- [x] 2.3 Verify with tests that personal rows are empty and not complete in it, that refreshing them sends no request and gives no failure, and that writing them gives an error
- [x] 2.4 Run one set of catalog tests on both sources: reading, order, saving, deleting and an error of the server

## 3. Wiring

- [x] 3.1 Move the tests of personal rows from the API to `FakeServer` where no test covers the same; verify by listing each removed test with the one that covers it in the pull request
- [x] 3.2 Bind the repositories in `dataModule` and the sources in `offlineModule` and `browserModule`, and remove the eleven `Api*` repositories and `RememberedData`; verify in `DataModuleTest` that both combinations give every repository, and that `:adminWeb:wasmJsBrowserDistribution` and `:androidApp:assembleDebug` build
- [x] 3.3 Verify with a view model test that the catalog has no mark and no filter for bags when they are never known, as the `admin-view` delta says
- [x] 3.4 Update the `data` part of `app/AGENTS.md`; verify that it names no removed class
- [x] 3.5 Try the admin view in a browser as an admin with an open bag: load, search, edit, delete, import and log out, without a request for bags
- [x] 3.6 Try an update of the Android app on an emulator, in a copy with its own application id: stored rows show without the server, and an edit that waited before the update is sent

## 4. No token in the browser

- [ ] 4.1 Add `NoTokenStore`, bind it in `browserModule` and move `InMemoryTokenStore` to `commonTest`; verify with a test that requests of the browser have no `Authorization` header, and that the admin view still logs in
