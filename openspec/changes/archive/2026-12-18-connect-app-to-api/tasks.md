## 1. Client generation (PR 2)
- [x] 1.1 Spike: OpenAPI Generator `kotlin` multiplatform output compiles for Android and Wasm; otherwise use the models-only fallback from design.md
- [x] 1.2 Generate into `:data` at build time from `api/openapi.json`; exclude from spotless, detekt, Sonar and Kover
- [x] 1.3 Add Ktor, kotlinx.serialization and generator versions to `libs.versions.toml`

## 2. Domain and repositories (PR 3)
- [x] 2.1 Domain types (`Roaster`, `Bean`, `FlavorTag`, id value classes), `DomainError`, repository interfaces
- [x] 2.2 `:data` implementations with mapping and error translation
- [x] 2.3 Tests with Ktor `MockEngine`: success, 401, 403, 404, network failure, empty lists

## 3. Dependency injection (PR 4)
- [x] 3.1 Koin (plain DSL): `dataModule(baseUrl)` in `:data` binds the `:domain` repository interfaces and needs an `HttpClientEngine` binding; `CatalogRepositories` removed
- [x] 3.2 `androidApp` (OkHttp) and `adminWeb` (Js) start Koin with their engine and a placeholder base URL
- [x] 3.3 `:data` added to Kover (generated package excluded) and to the Sonar sources and tests

## 4. Next changes (not part of this change)
- [ ] 4.1 `TokenStore` interface in `:domain`, Android secure-storage and Wasm implementations, bearer plugin, `AuthRepository`
- [ ] 4.2 Configurable base URL: `androidApp` has a debug-only `BuildConfig.API_BASE_URL` (release is an empty placeholder to replace here) and `adminWeb` a placeholder constant
- [ ] 4.3 Update `README.md` and remove the `Status:` lines this change satisfies
- [ ] 4.4 `:androidApp:assembleDebug`, `:adminWeb:wasmJsBrowserDevelopmentWebpack`, spotless, detekt and tests pass in CI
