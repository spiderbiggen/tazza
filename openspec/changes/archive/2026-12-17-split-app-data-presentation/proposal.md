## Why

`:shared` is a single placeholder module that would collect screens, view models, the API client and sync. Splitting it now, before the first screens and the API client land, fixes the layering once so the UI never reaches into network or storage code.

## What Changes

- `app/shared` is renamed to `app/presentation` (`com.spiderbiggen.tazza.presentation`): the root `App` composable, and later screens, view models and navigation. It depends on `:design` and `:domain`.
- New `app/data` module (`com.spiderbiggen.tazza.data`, Android and Wasm targets): empty for now, home of the API client, repositories, storage and sync. It depends on `:domain` only.
- `androidApp` and `adminWeb` depend on `:presentation` and `:data`; they are the place where the two are wired together.
- `app/AGENTS.md`, `README.md` and `sonar-project.properties` follow the new layout.

## Impact

- Affected specs: new `app-architecture`.
- Affected code: `app/settings.gradle.kts`, `app/shared` (renamed), `app/data`, `app/androidApp`, `app/adminWeb`, docs and Sonar config.

## Out of scope

Any code in `:data` (client generation, repositories, storage), dependency injection, screens and navigation, enforcing the module rules with a build check.
