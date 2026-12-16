## ADDED Requirements

### Requirement: Password login
`POST /v1/auth/tokens` SHALL accept a username, password and device name and, when the credentials match an active user, respond 201 with the token, shown once. Wrong credentials MUST respond 401 without revealing whether the username exists. The first admin SHALL be created at startup from `TAZZA_ADMIN_USERNAME` and `TAZZA_ADMIN_PASSWORD` when no users exist.

#### Scenario: Wrong password
- **WHEN** a client posts a wrong password
- **THEN** the system responds 401

### Requirement: Bearer authentication
Routes that need a caller SHALL read `Authorization: Bearer <token>` and respond 401 when it is missing, unknown or revoked. Only the SHA-256 hash of a token MUST be stored. A user MAY revoke only their own tokens.

#### Scenario: Anonymous catalog write
- **WHEN** a client without a token sends `POST /v1/beans`
- **THEN** the system responds 401

#### Scenario: Foreign token
- **WHEN** a user revokes another user's token
- **THEN** the system responds 404
