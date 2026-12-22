# Spec Delta

## MODIFIED Requirements

### Requirement: Configurable base URL
Each entry point SHALL supply the API base URL; `data` MUST NOT hard-code one.

#### Scenario: Debug build
- **WHEN** the debug Android build starts
- **THEN** it talks to the base URL configured for debug builds

#### Scenario: Release build
- **WHEN** the release Android build is made with `tazza.apiBaseUrl` as a Gradle property or in `local.properties`, or with `TAZZA_API_BASE_URL`
- **THEN** the app talks to that URL

#### Scenario: Release build without a usable URL
- **WHEN** a release task is run without `tazza.apiBaseUrl` or `TAZZA_API_BASE_URL`, or with a URL that is not https
- **THEN** the build fails at configuration time, and the app also refuses to start with such a URL

#### Scenario: Deployed admin view
- **WHEN** the Wasm admin view is served from a host other than localhost
- **THEN** it talks to the origin it was served from and ignores any `?api=` parameter

#### Scenario: Local admin view
- **WHEN** the Wasm admin view is served from localhost
- **THEN** it talks to `http://localhost:8080`, or to the `?api=` URL when that is an http or https URL
