## Why

`design` currently depends on `domain` only for `RoastLevel`. That ties theme and components to a domain type, so a domain change (a new roast level, a rename) ripples into the design layer, and components cannot be previewed or reused without the domain on the classpath.

## What Changes

- `design` gets its own `RoastTone` enum for the roast scale, used by `BeanThumb`, `RoastMeter` and the roast colours.
- `design` no longer depends on `domain` at all.
- `presentation` maps `RoastLevel` to `RoastTone`, like it already maps a brew method to a `BrewAccent`, with a test that every level maps.

## Impact

- Affected specs: `app-architecture`.
- Affected code: `app/design`, `app/presentation`, `app/AGENTS.md`, `sonar-project.properties`, the Kover module list.

## Out of scope

Other design types that might later mirror domain values; each gets its own mapping when it appears.
