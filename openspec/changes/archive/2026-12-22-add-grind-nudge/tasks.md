# Tasks

## 1. Domain and data

- [x] 1.1 Add the finer direction to the grinder model and map `finer_is` in `data`; verify mapping tests cover `lower` and `higher`
- [x] 1.2 Move `stepUp` and `stepDown` to `domain`, with their tests; verify the stepper still uses them and its tests pass
- [x] 1.3 Add the nudge rule as a pure function; verify tests cover each rating, no rating with an older sour brew, both finer directions, two dials, the end of the dial, less than a step left, a setting between two steps, a brew from before the calibration, and no brews of the bean
- [x] 1.4 Add the suggestion to each grinder in `GetEspressoStart`; verify tests cover several grinders, and that the starting setting and dose are unchanged
- [x] 1.5 Add the use case that returns a bean's brews with the suggestion; verify tests cover the grinder of the latest espresso, a newer brew with another method, a grinder that is no longer listed, failing methods, models or grinders, and failing brews

## 2. Bean detail screen

- [x] 2.1 Load the brews through the new use case in the view model; verify tests cover a suggestion, none, logged out, and a new suggestion after the reload
- [x] 2.2 Show the suggestion above the brews with `NudgeCard`, with strings and previews; verify node tests cover finer, coarser, unchanged, the end of the dial, two dials and no suggestion

## 3. Log form

- [x] 3.1 Offer the suggestion for the chosen grinder and fill it in when taken; verify tests cover opening with the last setting, taking it, ignoring it, choosing another grinder, no offer when nothing changes, and restoring the form after it was taken
- [x] 3.2 Show the offer below the grind setting with strings and previews; verify node tests cover one and two dials, no offer, and a disabled offer while saving

## 4. Documentation

- [x] 4.1 Rewrite the Purpose of `openspec/specs/recommendation/spec.md`, which still names `GET /v1/recommend`; verify the file no longer names the endpoint once the delta is archived
- [x] 4.2 Update the status in `README.md` and the use cases in `app/AGENTS.md`, with the rule that logic on personal data runs in the app; verify both match the code

## 5. Integration checks

- [x] 5.1 Run the app checks that CI runs; verify all pass
- [x] 5.2 On an Android emulator against a local API, log a sour, a bitter and a balanced espresso and check the scenarios of both screens in light and dark theme; note any that could not be checked (light: sour and bitter; dark: balanced, the end of the dial, no rating and a calibration; two dials, several grinders and failing grinder data were only checked in unit and node tests)

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- Archive the change after the pull request is approved.
