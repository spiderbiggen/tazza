# Spec Delta

## MODIFIED Requirements

### Requirement: Bearer authentication
Routes that need a caller SHALL read `Authorization: Bearer <token>` and respond 401 when it is missing, unknown or revoked. Only the SHA-256 hash of a token MUST be stored. A user MAY revoke only their own tokens.

#### Scenario: Anonymous revoke
- **WHEN** a client without a token sends `DELETE /v1/auth/tokens/{id}`
- **THEN** the system responds 401

#### Scenario: Anonymous catalog write
- **WHEN** a client without a token sends `PUT /v1/beans/{id}`
- **THEN** the system responds 401

#### Scenario: Foreign token
- **WHEN** a user revokes another user's token
- **THEN** the system responds 404
