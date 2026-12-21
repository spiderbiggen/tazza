# Tasks

## 1. Navigation check and setup

- [ ] 1.1 Add Navigation 3, Lifecycle (view model, runtime and Navigation 3 integration), Koin for Compose and `kotlinx-collections-immutable` to `libs.versions.toml` and `:presentation`, plus what these modules lack from the existing catalog: in `:presentation` the serialization plugin, `compose-components-resources` with Android resources enabled, preview tooling and `kotlinx-coroutines-test`, and in `:domain` the coroutines libraries; verify `:androidApp:assembleDebug` and `:adminWeb:wasmJsBrowserDevelopmentWebpack` succeed
- [ ] 1.2 Navigate between two throwaway screens; verify on Android that back, rotation and process death restore the back stack, and on Wasm that forward and on-screen back work. Record the browser back behaviour in `design.md`. If a target fails, stop and revisit the navigation decision
- [ ] 1.3 Add Compose UI test support and Robolectric for `:presentation` host tests; verify a trivial node assertion passes in `testAndroidHostTest`

## 2. Use cases

- [ ] 2.1 Add `GetBeans` and its result type to `domain`; verify tests cover joined names, a bean without a roaster, a failed roaster load and a failed bean load
- [ ] 2.2 Add `GetBeanDetail` and its result type to `domain`; verify tests cover resolved names, not found, a failed roaster load, a failed flavour tag load and an unknown tag

## 3. Design components

- [ ] 3.1 Let `BeanThumb` take an unknown roast and show a neutral tint; verify with light and dark previews
- [ ] 3.2 Add `TazzaTag`; verify with light, dark and font scale previews that it matches the mockup's static chip and has no click semantics

- [ ] 3.3 Add a back arrow icon to the design resources, drawn like the mockup's; verify it renders in a preview

## 4. Bean list

- [ ] 4.1 Add the list view model, UI state and error mapping; verify tests cover loading, content, empty, each error message and retry
- [ ] 4.2 Add the stateless list screen with string resources and previews; verify node tests cover a complete bean, a bean with only a name, a blend, the empty state, retry and tapping a row

## 5. Bean detail

- [ ] 5.1 Add the detail view model and UI state; verify tests cover content, not found, unavailable and retry
- [ ] 5.2 Add the stateless detail screen with string resources and previews; verify node tests cover all facts, missing facts, unknown roast, the not-found message with its back action, and retry

## 6. Wiring

- [ ] 6.1 Add `presentationModule` and load it in `androidApp` and `adminWeb`; verify a test resolves both view models from Koin with fake repositories
- [ ] 6.2 Replace the placeholder in `App()` with the two screens and remove the throwaway ones; verify both entry points build
- [ ] 6.3 Update the current state in `README.md`, and in `app/AGENTS.md` the layout, the load-once rule for view models and the screen test setup; verify the documented commands run as written

## 7. Integration checks

- [ ] 7.1 Run `spotlessCheck`, `detekt`, `:androidApp:lintDebug`, `testAndroidHostTest` and both app builds; verify all pass
- [ ] 7.2 On an Android emulator against a local API with a few beans, check every `bean-browsing` scenario in light and dark theme, including stopping the server and process death; note any that could not be checked
- [ ] 7.3 Open the admin view in a browser; verify it starts and shows the list, or the error state when CORS blocks the API

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- Archive the change after the pull request is approved.
