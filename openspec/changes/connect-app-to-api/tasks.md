## 1. Client generation (PR 2)
- [x] 1.1 Spike: OpenAPI Generator `kotlin` multiplatform output compiles for Android and Wasm; otherwise use the models-only fallback from design.md
- [x] 1.2 Generate into `:data` at build time from `api/openapi.json`; exclude from spotless, detekt, Sonar and Kover
- [x] 1.3 Add Ktor, kotlinx.serialization and generator versions to `libs.versions.toml`

## 2. Domain and repositories (PR 3)
- [x] 2.1 Domain types (`Roaster`, `Bean`, `FlavorTag`, id value classes), `DomainError`, repository interfaces
- [x] 2.2 `:data` implementations with mapping and error translation
- [x] 2.3 Tests with Ktor `MockEngine`: success, 401, 403, 404, network failure, empty lists

## 3. Auth, wiring and docs (PR 4)
- [ ] 3.1 `TokenStore` interface in `:domain`, Android secure-storage and Wasm implementations, bearer plugin, `AuthRepository`
- [ ] 3.2 Koin modules and base URL in `androidApp` and `adminWeb`
- [ ] 3.3 Update `app/AGENTS.md`, `README.md`, the Kover module list, and remove the `Status:` lines this change satisfies
- [ ] 3.4 `:androidApp:assembleDebug`, `:adminWeb:wasmJsBrowserDevelopmentWebpack`, spotless, detekt and tests pass in CI
