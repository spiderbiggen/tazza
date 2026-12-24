# Spec Delta

## MODIFIED Requirements

### Requirement: Repositories behind domain interfaces
`domain` SHALL define repository interfaces for the API resources the app uses, returning `Either` with a typed domain error on the left. `data` SHALL implement them over the generated client and map API models to domain types.

#### Scenario: Bean not found
- **WHEN** the API responds 404 to `GET /api/v1/beans/{id}`
- **THEN** the repository returns `NotFound` on the left and does not throw

#### Scenario: Server unreachable
- **WHEN** the request fails at the network level
- **THEN** the repository returns `Unavailable` on the left

### Requirement: Device-token login
The app SHALL log in with username, password and a device name through `POST /api/v1/auth/tokens` and keep the returned token behind a `domain` `TokenStore`. Later requests SHALL carry it as a bearer token. Android SHALL keep the token in an encrypted DataStore (Tink, key in the Android Keystore). The Wasm admin view SHALL keep it in memory only, since browser storage is readable by any script on the page.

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
Logout SHALL revoke the token with `DELETE /api/v1/auth/tokens/{id}` and clear the store, even when the server cannot be reached; a token the server no longer knows (401 or 404) counts as revoked. Tokens MUST NOT be logged, including in error causes.

#### Scenario: Logout while the server is unreachable
- **WHEN** the revoke request fails
- **THEN** the stored token is cleared anyway and the failure is returned to the caller

#### Scenario: Key lost after a restore
- **WHEN** the encrypted token file cannot be decrypted, for example after a restore onto another device
- **THEN** the store behaves as logged out and a new login works
