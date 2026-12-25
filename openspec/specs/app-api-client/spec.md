# app-api-client Specification

## Purpose

How the app talks to the REST API: a client generated from `api/openapi.json`, repositories behind `domain` interfaces, device-token login and the base URL.

## Requirements

### Requirement: Generated API client
The `data` module SHALL contain a Ktor client and model types generated from `api/openapi.json` at build time. Generated code MUST NOT be committed or edited by hand, and MUST NOT be visible outside `data`.

#### Scenario: Spec change
- **WHEN** `api/openapi.json` gains a field on `Bean`
- **THEN** a rebuild exposes it on the generated model without hand edits

### Requirement: Repositories behind domain interfaces
`domain` SHALL define repository interfaces for the API resources the app uses, returning `Either` with a typed domain error on the left. `data` SHALL implement them over the generated client and map API models to domain types.

#### Scenario: Bean not found
- **WHEN** the API responds 404 to `GET /api/v1/beans/{id}`
- **THEN** the repository returns `NotFound` on the left and does not throw

#### Scenario: Server unreachable
- **WHEN** the request fails at the network level
- **THEN** the repository returns `Unavailable` on the left

### Requirement: Device-token login
The app SHALL log in with username, password and a device name through `POST /api/v1/auth/tokens` and keep the returned token behind a `domain` `TokenStore`. Later requests SHALL carry it as a bearer token. Android SHALL keep the token in an encrypted DataStore (Tink, key in the Android Keystore). The Wasm admin view SHALL log in through `POST /api/v1/auth/session` instead and never see a token, since a script on the page could read it.

#### Scenario: Successful login
- **WHEN** the server responds 201 with a token
- **THEN** the token is stored and the next request carries `Authorization: Bearer <token>`

#### Scenario: Wrong password
- **WHEN** the server responds 401 to the login request
- **THEN** the repository returns `Unauthorized` and stores nothing

#### Scenario: Anonymous catalog read
- **WHEN** no token is stored and a screen reads beans
- **THEN** the request is sent without an `Authorization` header

### Requirement: Logout and token hygiene
Logout of a device SHALL revoke the token with `DELETE /api/v1/auth/tokens/{id}` and clear the store, even when the server cannot be reached; a token the server no longer knows (401 or 404) counts as revoked. Tokens MUST NOT be logged, including in error causes.

#### Scenario: Logout while the server is unreachable
- **WHEN** the revoke request fails
- **THEN** the stored token is cleared anyway and the failure is returned to the caller

#### Scenario: Logout of the admin view
- **WHEN** the admin view logs out and the server cannot be reached
- **THEN** it counts as still logged in, because only the server can remove the cookie

#### Scenario: Key lost after a restore
- **WHEN** the encrypted token file cannot be decrypted, for example after a restore onto another device
- **THEN** the store behaves as logged out and a new login works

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
