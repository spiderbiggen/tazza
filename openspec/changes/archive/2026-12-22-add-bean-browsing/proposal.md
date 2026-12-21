# Proposal

## Why

The app has an API client, repositories, a theme and shared components, but it still shows a placeholder text. Browsing beans is the smallest feature that uses all of them end to end, and it sets the pattern (navigation, view models, state, errors, strings) that later screens follow.

## What Changes

- Add a bean list screen showing every bean in the catalog, with loading, empty, error and retry states.
- Add a read-only bean detail screen, opened by tapping a row.
- Replace the placeholder in `App()` with navigation between the two, on Android and in the admin view.
- Add use cases that combine beans with roaster names and flavour tag names. Beans are still shown when those names cannot be loaded.
- Design module: add a static tag, and let the bean thumbnail show a bean whose roast level is unknown.
- Correct the `design-system` spec where it allows `design` to depend on `domain`. `app-architecture` forbids it and the code follows that.

### Out of scope

- Search, barcode scan, filters and the type tabs of the catalog mockup.
- The bottom bar, the navigation rail and list and detail side by side.
- Login screen, adding or editing beans, "Add bag", bags, recipes and brews.
- Bean photos, pull-to-refresh, offline cache and paging.
- Seed data, API changes and CORS for a locally served admin view.
- Bringing `design/mockups.html` up to date with the published design.

## Capabilities

### New Capabilities

- `bean-browsing`: how the app lists the beans in the catalog and shows one bean's details.

### Modified Capabilities

- `app-architecture`: a screen now reads through the domain interfaces, so both `Status: partial` lines go away.
- `design-system`: the theme wraps real screens, the thumbnail covers an unknown roast, a static tag joins the shared components, and the design module's allowed dependencies are corrected.

## Impact

- Code: `app/domain` (use cases), `app/presentation` (screens, view models, navigation, strings, Koin module), `app/design` (thumbnail, tag), `app/androidApp` and `app/adminWeb` (load the presentation module), `app/gradle/libs.versions.toml`.
- New dependencies: Navigation 3, Lifecycle view model and runtime for Compose, Koin for Compose, `kotlinx-collections-immutable`, and Compose UI test support with Robolectric for host tests.
- Docs: `README.md` and `app/AGENTS.md`.
- No API or database changes.
