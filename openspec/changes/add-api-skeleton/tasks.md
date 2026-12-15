## 1. API
- [x] 1.1 axum service with `/v1/health`
- [x] 1.2 `openapi` and `healthcheck` subcommands, committed `api/openapi.json`
- [x] 1.3 Distroless Dockerfile
- [x] 1.4 Build the image and run the healthcheck in a container

## 2. App
- [x] 2.1 Gradle project with shared, Android and Wasm admin modules
- [x] 2.2 Verify `assembleDebug` and `wasmJsBrowserDevelopmentWebpack` (versions unchanged, JDK 21; adminWeb needed explicit Compose deps)
- [x] 2.3 CI job for the app

## 3. Next changes
- [x] 3.1 Postgres, migrations, auth tokens (change `add-postgres-and-auth`)
- [ ] 3.2 OTLP export
