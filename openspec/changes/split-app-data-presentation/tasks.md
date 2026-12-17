## 1. Modules
- [x] 1.1 Rename `app/shared` to `app/presentation` and update packages, namespace and entry points
- [x] 1.2 Add the `app/data` module depending on `:domain`
- [x] 1.3 Update `app/AGENTS.md`, `README.md` and `sonar-project.properties`
- [ ] 1.4 `:androidApp:assembleDebug`, `:adminWeb:wasmJsBrowserDevelopmentWebpack`, spotless and detekt pass in CI

## 2. Next changes
- [ ] 2.1 Generate the API client into `:data` and add repositories behind `domain` interfaces
- [ ] 2.2 Dependency injection (Koin) in the entry points
