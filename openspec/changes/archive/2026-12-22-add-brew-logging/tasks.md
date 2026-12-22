# Tasks

## 1. Domain and data

- [x] 1.1 Add the domain models and repository interfaces for methods, grinders and brews, and implement them over the generated client; verify tests cover mapping, an unknown enum value, and 401, 404 and 422
- [x] 1.2 Add a use case that builds the form's starting values; verify tests cover a repeat brew, a brew from before the calibration, a first brew, and no, one and several grinders

## 2. Login

- [x] 2.1 Add the login view model, with the device name supplied by both entry points; verify tests cover success, wrong credentials, an unreachable server, empty fields and a double submit
- [x] 2.2 Add the login screen with strings and previews, and its navigation key; verify node tests cover the hidden password, the disabled button, progress and each message
- [x] 2.3 Open the login only when needed and continue afterwards; verify tests cover continuing to the form, going back, and returning to a form with its values

## 3. Log form

- [x] 3.1 Add the form's view model, with its values in saved state; verify tests cover validation, stepping and range ends, the ratio, reusing the id and time on a retry, a changed value on a retry, and restoring the values
- [x] 3.2 Add the form screen with strings and previews, reusing the design components and extending `TazzaStepper` for a typed value; verify node tests cover one and two dials, no grinder, a grinder choice, a failed save and the disabled save button
- [x] 3.3 Give each text field a `TextFieldState` and the password a secure field (#51); verify the build has no text field deprecation warnings, and tests cover typing, a key typed right before saving, and restoring what was typed

## 4. History

- [x] 4.1 Load the brews on the bean detail screen separately from the bean, and again after saving; verify view model tests cover logged out, empty, content, a failure with retry, and the reload
- [x] 4.2 Show the brews and the "Log brew" action; verify node tests cover a full brew, one with only the required fields, and each state of the section
- [x] 4.3 Update the status in `README.md` and the reload exception in `app/AGENTS.md`; verify both match the code

## 5. Integration checks

- [x] 5.1 Run the app checks that CI runs; verify all pass
- [x] 5.2 On an Android emulator against a local API, check the `app-login` and `brew-logging` scenarios in light and dark theme, including stopping the server, revoking the token and process death; note any that could not be checked (all could be checked; the text fields of 3.3 were checked again afterwards, in light theme and in Chrome)
- [x] 5.3 Build and start the admin view; verify the bean screens still work, or show the error state when CORS blocks the API

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- Archive the change after the pull request is approved.
