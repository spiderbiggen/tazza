# Tasks

## 1. Domain and data

- [x] 1.1 Add `saveBean`, `saveRoaster` and `saveGrinder` to the repository interfaces and implement them over the generated client, with `notes` on `UserGrinder` and `aliases` on `GrinderModel`; verify tests cover the request of a full and a minimal row, and 401, 403, 422 and an unreachable server
- [x] 1.2 Add the signal that a bean was saved to `BeanRepository`; verify tests cover that it emits after a success and not after a failure
- [x] 1.3 Add the use case that stores a bean with its new roaster; verify tests cover no roaster, an existing one, a new one, a failure of either request, and a retry with the same ids

## 2. Navigation and login

- [x] 2.1 Give `LoginKey` a destination and add the keys of both forms to `navConfiguration`; verify the key tests cover saving and restoring each, and `AppTest` still covers continuing to the log form and going back

## 3. New bean

- [x] 3.1 Add the form's view model, with its values and ids in saved state; verify tests cover a blank name, splitting notes, matching and choosing a roaster, text without a choice, failed choices with a retry, a failed save, a second submit, a rejected token, and restoring the values
- [x] 3.2 Add the form screen with strings and previews; verify node tests cover the roaster suggestions, "Add" being offered only without a match, progress, each message and the disabled save button
- [x] 3.3 Offer to add a bean from the list, also when it is empty, with a login first when needed, and show the bean after saving; verify tests cover both ways in, and that going back leads to the list
- [x] 3.4 Reload the list after a bean is saved; verify view model tests cover that the content stays, and that a failed reload is repeated the next time

## 4. New grinder

- [x] 4.1 Add the form's view model and screen with strings and previews; verify tests cover no model, a model with aliases, models that fail to load, a failed save, a retry with the same id, a rejected token, and restoring the values
- [x] 4.2 Offer to add a grinder in the log form, and select it afterwards; verify tests cover no, one and several grinders, a typed dose that is kept, going back without saving, a failed reload, and a log form restored after the grinder was saved

## 5. Documentation

- [x] 5.1 Update the status and "Adding data by hand" in `README.md`, which stays for corrections, calibration and what the forms leave out, and `app/AGENTS.md` where a convention or package changes; verify both match the code

## 6. Integration checks

- [x] 6.1 Run the app checks that CI runs; verify all pass
- [x] 6.2 On an Android emulator against an empty local API, go from login to a new bean with a new roaster, a first grinder and a logged espresso, in light and dark theme; also check stopping the server, revoking the token and process death in both forms, and note anything that could not be checked (all could be checked, on Android 14: the bean form empty and filled in light theme, with failures in dark; the grinder form the other way round)
- [x] 6.3 Build and start the admin view; verify the bean screens still work, or show the error state when CORS blocks the API (both seen in Chrome, the list with fixed data from the page's own origin)

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- Archive the change after the pull request is approved.
- Propose the editing change next.
