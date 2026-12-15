## 1. API
- [x] 1.1 axum service with `/v1/health`
- [x] 1.2 `openapi` and `healthcheck` subcommands, committed `api/openapi.json`
- [x] 1.3 Distroless Dockerfile
- [ ] 1.4 Build the image and run the healthcheck in a container

## 2. App
- [x] 2.1 Gradle project with shared, Android and Wasm admin modules
- [ ] 2.2 Verify `assembleDebug` and `wasmJsBrowserDevelopmentRun`; bump versions
- [ ] 2.3 CI job for the app

## 3. Next changes
- [ ] 3.1 Postgres, migrations, auth tokens
- [ ] 3.2 OTLP export
