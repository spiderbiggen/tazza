# Tazza app: notes for coding agents

Kotlin/Compose Multiplatform client. Read the root `AGENTS.md` first for the workflow (OpenSpec, PRs, Conventional Commits with the `app` scope) and `README.md` for commands. The conventions follow `spiderbiggen/manhwa-reader` so both apps read alike; where that repo uses tooling Tazza does not have yet, it is listed under "Not set up yet".

## Build

- Needs JDK 21 and the Android SDK. The Gradle daemon JVM is pinned in `gradle/gradle-daemon-jvm.properties` (regenerate with `./gradlew updateDaemonJvm --jvm-version=21`). Gradle 9.9.4; AGP 9 with built-in Kotlin, so the library modules use `com.android.kotlin.multiplatform.library` and `androidApp` is a plain Android application module. Kotlin and Android targets are set to 21.
- Versions live in `gradle/libs.versions.toml`; add dependencies there and reference them as `libs.`, never inline. Renovate bumps them. Treat the Gradle files and the catalog as the source of truth over this document.
- Verified with the pinned versions: `./gradlew :androidApp:assembleDebug` and `./gradlew :adminWeb:wasmJsBrowserDevelopmentWebpack`. CI builds the app; run the relevant task before finishing a change.
- Formatting is Spotless with ktfmt (kotlinlang style): run `./gradlew spotlessApply` before committing; CI runs `spotlessCheck`, `detekt` (config in `config/detekt/detekt.yml`) and `:androidApp:lintDebug`, then `testAndroidHostTest` and the Android and Wasm builds.
- Coverage is Kover on `:domain`, `:data`, `:design` and `:presentation` (the generated `data.api` package is excluded in the root `kover { reports }` filter and `:data` sources are listed in `sonar-project.properties`): `./gradlew testAndroidHostTest koverXmlReport` writes `build/reports/kover/report.xml`, which the Sonar workflow imports. Add new modules with tests to the root `kover(...)` list and apply the plugin there.
- The app version is `tazza.version` in `gradle.properties`, shared with the API; `androidApp` derives `versionCode` from it. `assembleRelease` signs the APK when `tazza.signing.keystore` (a path), `tazza.signing.alias` and `tazza.signing.password` are set, and leaves it unsigned otherwise. These and `tazza.apiBaseUrl` are read from a Gradle property, then `local.properties`, then the environment (`SIGNING_KEYSTORE`, `SIGNING_ALIAS`, `SIGNING_PASSWORD`, `TAZZA_API_BASE_URL`).
- Don't commit `local.properties`, keystores or anything else machine-specific.

## Layout

- `androidApp/` is the Android entry point and `adminWeb/` the Kotlin/Wasm admin view. Keep them thin: they wire `data` into `presentation` (dependency injection) and start the UI; no business logic.
- API types and the client are generated from `api/openapi.json` into `data/build/generated/openapi` by `:data:generateApiClient` (OpenAPI Generator `kotlin`, `multiplatform` library; it runs as part of compiling `:data`). Nothing generated is committed, and the generated declarations are made `internal` so they stay inside `:data`. They live under `build/`, so spotless, detekt, Sonar and Kover never see them (keep it that way when adding `:data` to the Kover list). Never hand-edit generated code or the spec; change the Rust API and regenerate. The Ktor engine and the `TokenStore` are per platform and supplied by the entry point (OkHttp on Android, Js on Wasm). On Android the token is an encrypted DataStore file (`createAndroidTokenStore`: Tink AES-256 GCM, keyset wrapped by an Android Keystore key, call it once); both files are excluded from backups in `androidApp/src/main/res/xml`, and an unreadable file means logged out. Wasm keeps it in memory.
- Modules follow clean architecture, like manhwa-reader, and dependencies point inward only:
  - `domain` (`com.spiderbiggen.tazza.domain`): plain Kotlin, business logic and domain types, no project dependencies and no platform or UI libraries. Packages are split by role, not by feature: `models` (types, ids, `DomainError`, `RoastLevel`), `repositories` (interfaces) and `usecases` (`GetBeans`, `GetBeanDetail`, `GetEspressoStart`: they join data from several repositories; a failure to load only the names is not an error).
  - `data` (`...tazza.data`): repositories and platform or network integration (API client, storage, sync). Depends on `domain` only. Repository implementations live in `data/.../repositories` (with `mapping` and `network` helpers) and are bound to the `domain` interfaces by `dataModule(baseUrl)`, which needs an `HttpClientEngine` binding from the entry point; the generated client never leaves the module.
  - `design` (`...tazza.design`): theme and reusable components. Depends on no other project module: it has its own types (such as `RoastShade`, `BrewAccent`) and `presentation` maps domain values to them.
  - `presentation` (`...tazza.presentation`): screens, view models and navigation. Depends on `design` and `domain`, never on `data`; it sees repositories only through interfaces defined in `domain`. Mapping domain types to design types, such as a roast level to a `RoastShade` (`presentation/mapping`) or a brew method to a `BrewAccent`, happens here. `App()` holds the Navigation 3 back stack; every screen has a serializable key in `navigation/NavKeys.kt` that must also be registered in `navConfiguration`, because Wasm has no reflection. Each feature has a package (`beans`, `brews`, `login`) with, per screen, a view model with its sealed UI state, a composable that collects it and a stateless one; `components` holds what screens share. `presentationModule` provides the use cases and view models, and both entry points load it next to `dataModule` and bind the `DeviceName` that a login is listed under.
  - `androidApp` and `adminWeb` depend on `presentation` and `data` and bind the two together.
- Use `expect`/`actual` only when common code cannot do it.

## Conventions

These apply to new code; adopt a library when the feature needs it, not before.

- **Errors**: Arrow `Either<Error, Success>` for operations that can fail, error on the left. No `!!` or unchecked casts.
- **Types**: value classes for ids (`@JvmInline @Serializable value class BeanId(val value: String)`). Ids are client-generated UUIDv7 strings, like in the API.
- **Use cases**: `fun interface` with a `suspend operator fun invoke`.
- **State**: `StateFlow` for UI state and `SharedFlow` for events, shared with `SharingStarted.WhileSubscribed(500)`. Emit immutable state, use `kotlinx-collections-immutable` for lists in it, and collect with `collectLatest`. A view model that loads data once (no upstream flow) loads it when created and again on retry, into a `MutableStateFlow`: `WhileSubscribed` would reload it on every return to the screen. Data that another screen changes is the exception, such as the brews of a bean, or a load that has to be repeated after a login: start it with `onStart` on that flow, shared with `WhileSubscribed`, not from the composable. What is shown stays until the new data is there, and the view model itself reads the `MutableStateFlow`, because the shared one stands still while nobody collects it. Text the user typed goes into the `SavedStateHandle`, a form as one JSON string (`LogBrewForm`), so it survives the system ending the app. A password is never saved.
- **Injection and networking**: constructor parameters with Koin modules in the plain DSL, no annotations or compiler plugin (no Hilt). `:data` exposes `dataModule(baseUrl)`; `androidApp` and `adminWeb` start Koin with it plus a module binding their platform engine (OkHttp, Js), Ktor for HTTP, kotlinx.serialization for JSON, Coil for images.
- **Compose**: colours, shapes, typography and reusable components come from the design layer and `MaterialTheme`. Prefer Material 3 components and stateless composables with hoisted state. Keep `@Preview` functions in the same file as the composable they preview, as private functions; use `@PreviewLightDark` (and `@PreviewFontScale` where text matters), and put shared preview helpers and sample data in a `preview` package. Dark mode is the primary theme (warm, coffee-brown tones); check both themes when touching UI.
- **Coroutines**: `Dispatchers.Main` for UI, `Default` for CPU work, `viewModelScope` for view models, `yield()` in long loops.
- **Naming**: camelCase functions and variables, PascalCase types, SCREAMING_SNAKE_CASE constants. Write KDoc on public declarations you add or change; keep inline comments for non-obvious "why".
- Never log tokens or other secrets. The bearer token goes in platform secure storage, not in plain preferences or source. The release API URL comes from `tazza.apiBaseUrl` or `TAZZA_API_BASE_URL`, never from source; release tasks fail at configuration time without a https one. `TokenStore` is the one place it is kept; `data` adds it to requests through the bearer plugin, `AuthToken.toString` hides the secret, and login redacts decode errors so a malformed token response cannot leak it. No Ktor logging plugin.
- Keep changes minimal and match `openspec/specs/`; don't add features that aren't in a spec or change. Avoid unrelated formatting or refactoring.

## Testing

- Add or update tests for behaviour changes, including failure and edge cases. Use descriptive backtick names, preferably `` `given X when Y then Z` ``. Test stateless screen overloads (state in, callbacks out) and assert on nodes and callbacks, not screenshots.
- Use case and view model tests live in `commonTest` with fakes. Screen tests live in `presentation/src/androidHostTest` and run with `runComposeUiTest` on Robolectric (`@RunWith(RobolectricTestRunner::class)`; the SDK and native graphics are set in `robolectric.properties`). They run with `./gradlew testAndroidHostTest`.
- User-facing text goes in `presentation/src/commonMain/composeResources/values/strings.xml`. Do not escape apostrophes there: Compose resources show the backslash.
- Say when a change could not be verified on a device or emulator; CI has none.

## Not set up yet

The Compose stability check and the commit-message hook that manhwa-reader has. Add them in their own change rather than alongside a feature, and update this file when they land.
