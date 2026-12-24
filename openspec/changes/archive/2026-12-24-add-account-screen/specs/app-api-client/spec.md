# Spec Delta

## MODIFIED Requirements

### Requirement: Logout and token hygiene
Logout SHALL revoke the token with `DELETE /v1/auth/tokens/{id}` and clear the store, even when the server cannot be reached; a token the server no longer knows (401 or 404) counts as revoked. Tokens MUST NOT be logged, including in error causes.

#### Scenario: Logout while the server is unreachable
- **WHEN** the revoke request fails
- **THEN** the stored token is cleared anyway and the failure is returned to the caller

#### Scenario: Key lost after a restore
- **WHEN** the encrypted token file cannot be decrypted, for example after a restore onto another device
- **THEN** the store behaves as logged out and a new login works
