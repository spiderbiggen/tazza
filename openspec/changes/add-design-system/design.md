## Context

Material 3 is the base so stock components (chips, text fields, sheets, navigation bar) keep working. The module only adds what Material does not have, and sets tokens.

## Decisions

- Separate module, not a package in `shared`, so `adminWeb` and later modules can depend on the design without pulling in app code.
- Accent: the theme takes the current `BrewMethod` and replaces `tertiary` and `tertiaryContainer`; `primary` never changes. Light theme mixes every accent toward `#2A1608` (58% accent) for contrast.
- Extra tokens (success, warning, roast colours) are in a `CompositionLocal` (`TazzaTheme.extra`) instead of misusing Material roles.
- Fonts are parameters. Fonts are bundled when screens land, using Compose resources.
- No icon library: the few glyphs the components need (bean, star, check) are drawn.

## Risks

The module was written without an Android SDK in the authoring environment. It must be built once with `./gradlew :androidApp:assembleDebug :adminWeb:wasmJsBrowserDevelopmentWebpack` before merge.
