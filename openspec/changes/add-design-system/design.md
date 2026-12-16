## Context

Material 3 is the base so stock components (chips, text fields, sheets, navigation bar) keep working. The module only adds what Material does not have, and sets tokens.

## Decisions

- Separate module, not a package in `shared`, so `adminWeb` and later modules can depend on the design without pulling in app code.
- Accent: the theme takes a `BrewAccent` chosen by the caller (named by hue: amber, orange, rose, sage; the presentation layer maps a brew method to one) and replaces `tertiary` and `tertiaryContainer`; `primary` never changes. Light theme mixes every accent toward `#2A1608` (58% accent) for contrast.
- Extra tokens (success, warning, roast colours) are in a `CompositionLocal` (`TazzaTheme.extra`) instead of misusing Material roles.
- The module may depend on `:domain` (plain Kotlin) for basic value types such as `RoastLevel`, which the roast meter, bean thumbnail and roast colours take, but never on `:data`. Richer domain models stay out: the presentation layer maps them (a brew method to a `BrewAccent`).
- Fonts are parameters. Fonts are bundled when screens land, using Compose resources.
- No icon library: the few glyphs the components need (bean, star, check) are Android vector drawable XML files in `design/src/commonMain/composeResources/drawable`, loaded with Compose resources (`painterResource`).
