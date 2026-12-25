## MODIFIED Requirements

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
