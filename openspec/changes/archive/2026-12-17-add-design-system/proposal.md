## Why

The look of the app is decided (see `design/`), but the code has only a placeholder `MaterialTheme`. A shared design module fixes tokens and components once so every screen, on Android and in the Wasm admin view, is built from the same parts.

## What Changes

- New Gradle module `app/design` (Kotlin/Compose Multiplatform library, Android and Wasm targets), used by `shared`.
- `TazzaTheme`: Material 3 light and dark colour schemes, shapes, type scale, spacing, plus extra colours (success, warning, brew accent, roast colours), depending only on basic domain value types (`RoastLevel` from `:domain`), never on `:data`.
- Hybrid accent: crema `primary` for chrome, `tertiary` follows a brew accent chosen by the caller.
- Components (one file each, with `@PreviewLightDark` previews): filter chip, status pill, roast meter, card, nudge card, text field, stat value, rating stars, bean thumbnail (glyph or photo), stepper.
- `design/` holds the tokens and clickable mockups the module follows.

## Impact

- Affected specs: new `design-system`.
- Affected code: `app/design`, `app/settings.gradle.kts`, `app/shared`.

## Out of scope

Bundling the Fredoka and Nunito font files (the theme takes font families as parameters and falls back to the platform default), screens, navigation, image loading, tablet layouts, any API or data change.
