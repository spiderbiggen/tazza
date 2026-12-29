# Tasks

Each group ends with `./gradlew spotlessApply detekt testAndroidHostTest` passing. The groups are one pull request, with group 1 as its own commit.

## 1. Versions

- [x] 1.1 Set `compose` to 1.14.0-alpha01 and `navigation3` to 1.3.0-alpha01 in the catalog, and the compile SDK of `data`, `design`, `domain` and `presentation` to 37.2; verify that `:androidApp:assembleDebug`, `:androidApp:assembleRelease`, `:androidApp:lintDebug` and `:adminWeb:wasmJsBrowserDistribution` build, with no other version warning than the one about Coil
- [x] 1.2 Try the admin view in a browser: log in, open the catalog, and see that a photo of a bean loads and that a new one can be chosen and saved

## 2. Direction

- [x] 2.1 Let `Navigator` remember the screen that was shown before the last move, with a detail beside its list counting as that list; verify in `NavigatorTest` for `open`, `goBack`, `replace` and `showMain`
- [x] 2.2 Add the function that gives the direction of a main screen; verify with tests for a later and an earlier screen, back to Home with the button and during the gesture, a bean that opens and closes, and two panes

## 3. Movement

- [x] 3.1 Use the expressive theme in `TazzaTheme` and its spring in `slideOpen` and `slideClosed`; verify that the tests in `AppTest` that open and close screens pass
- [x] 3.2 Move the content of the main screens with the bar and the rail in place, mark the current screen, and turn off the transition of the gesture in `mainScreen()`; verify in `MainMotionTest`, with the clock stopped halfway, that the content is moved to the right side and the bar is not, for the bar and for the rail
- [x] 3.3 Verify in a test that a list keeps its place when a bean opens and closes above it, that Home is as it was after another main screen, and that the pages are gone or in place when the clock has run on

## 4. On a device

- [x] 4.1 Go through every scenario of the delta on an emulator with a release build, with the animations slowed down: also a swipe back during opening, a cancelled swipe, a page two levels deep, fast taps in the bar, and a window with the rail and with two panes
- [x] 4.2 Give the owner a build for their phone, and change the springs if they do not feel right
