## Context

`api/openapi.json` is generated from the Rust code and checked for drift in CI, so it is the contract. The app is Kotlin Multiplatform with Android and Wasm targets, so the client must work in common code on both.

## Decisions

- **Generator**: OpenAPI Generator's Gradle plugin with the `kotlin` generator, `library=multiplatform`, Ktor and kotlinx.serialization, output under `build/generated` and wired into `commonMain` of `:data`. First task is a spike that confirms the Wasm target compiles; if it does not, fall back to generating models only and writing the thin Ktor calls by hand in `:data`, still driven from the spec's paths.
- **Layering**: generated types never leave `:data`. Repositories map them to domain types, so API changes do not ripple into `presentation`.
- **Errors**: repository methods return `Either<DomainError, T>`. HTTP 401 maps to `Unauthorized`, 403 to `Forbidden`, 404 to `NotFound`, 4xx validation to `Invalid`, and network or 5xx failures to `Unavailable`. Exceptions never cross the repository boundary except cancellation.
- **Auth**: a Ktor plugin adds `Authorization: Bearer` from `TokenStore` when a token exists. Catalog reads work without one. Tokens are never logged.
- **Ids**: `RoasterId`, `BeanId` and friends are `@JvmInline value class` over the API's UUID string.
- **Time**: `kotlinx-datetime` for timestamps.
- **Injection**: Koin with the plain DSL. `:data` exposes `dataModule(baseUrl)`, which binds the `:domain` repository interfaces and expects an `HttpClientEngine` binding; each entry point supplies its engine (OkHttp on Android, Js on Wasm) and starts Koin.
- **Base URL**: provided by each entry point (BuildConfig on Android, a constant or query parameter on Wasm), never hard-coded in `:data`.

## Risks

- The generator's Wasm support may lag; mitigated by the fallback above.
- Generated code can trip detekt, spotless and Sonar. It is excluded from those and from coverage.
