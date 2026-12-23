# Tasks

## 1. Domain and data

- [x] 1.1 Add the bag model, its repository and `bagId` on a brew, implemented over the generated client; verify tests cover the request and response of a full and a minimal bag, deleting, a brew with and without a bag, and a failure
- [x] 1.2 Add the grams left and rest status; verify tests cover each boundary, no weight, no roast date and more brewed than the bag held
- [x] 1.3 Add the use cases for the overview, with finished bags per bean, and for one bag; verify tests cover averages, brews without a bag, brews left, a missing bag and failures

## 2. Navigation

- [x] 2.1 Add the navigation bar with its icons to `design`, and the main screens and new keys to the app; verify tests cover switching, going back, hiding the bar, and saving and restoring each key

## 3. Screens

- [x] 3.1 Add My bags; verify tests cover logged out, empty, open and finished bags, search, buying again, and loading again after a brew
- [x] 3.2 Add the bag form to add and correct a bag; verify tests cover the date and size choices, an invalid size, fields that are kept, a failed save, a retry with the same id, a rejected token and restoring the values
- [x] 3.3 Add a bag's screen with finishing, reopening, correcting and deleting; verify tests cover each, a failure, and a bag that no longer exists
- [x] 3.4 Offer to add a bag on the bean screen, with a login first when needed; verify tests cover both ways in
- [x] 3.5 Offer the open bags in the log form; verify tests cover each way a bag is selected, choosing none, and the stored brew

## 4. Documentation and checks

- [x] 4.1 Update `README.md` and `app/AGENTS.md`; verify both match the code
- [x] 4.2 Run the app checks that CI runs; verify all pass
- [x] 4.3 On an Android emulator against a local API, add a bag, brew from it, finish and find it again, in light and dark theme; note anything that could not be checked (all could be checked, on Android 14, with the server stopped during a change and the app ended in the form)
