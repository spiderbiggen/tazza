# Auth Specification

## Purpose
Per-device bearer tokens tied to a user, with admin and user roles.

## Requirements

### Requirement: Device tokens
`POST /api/v1/auth/tokens` SHALL issue a bearer token per device, tied to a user. Tokens MUST be stored hashed. `DELETE /api/v1/auth/tokens/{id}` revokes one token.

#### Scenario: Revocation
- **WHEN** a token is revoked
- **THEN** requests using it respond 401

### Requirement: Roles
Each user SHALL have role `admin` or `user`. No finer roles exist.

#### Scenario: Admin edit
- **WHEN** an admin edits a shared row created by another user
- **THEN** the edit succeeds

### Requirement: Public surface
Without a token, only catalog reads, public recipes, public images and the health check SHALL be reachable. Token endpoints MUST have stricter rate limits, per client address; above them the API responds 429 with a `Retry-After` header. The address SHALL come from a header only when that header is configured. Uploads MUST have a size limit.

#### Scenario: Personal read
- **WHEN** an anonymous client requests `GET /api/v1/brews`
- **THEN** the system responds 401

#### Scenario: Guessing passwords
- **WHEN** a client sends its eleventh login within a few seconds
- **THEN** the system responds 429 without checking the password, and a client with another address can still log in

#### Scenario: Made-up address
- **WHEN** no header is configured and a client sends a different `CF-Connecting-IP` with each login
- **THEN** all of them count for the address of its connection

### Requirement: Password login
`POST /api/v1/auth/tokens` SHALL accept a username, password and device name and, when the credentials match an active user, respond 201 with the token, shown once. Wrong credentials MUST respond 401 without revealing whether the username exists. The first admin SHALL be created at startup from `TAZZA_ADMIN_USERNAME` and `TAZZA_ADMIN_PASSWORD` when no users exist.

#### Scenario: Wrong password
- **WHEN** a client posts a wrong password
- **THEN** the system responds 401

### Requirement: Bearer authentication
Routes that need a caller SHALL read `Authorization: Bearer <token>` and respond 401 when it is missing, unknown or revoked. Only the SHA-256 hash of a token MUST be stored. A user MAY revoke only their own tokens.

#### Scenario: Anonymous revoke
- **WHEN** a client without a token sends `DELETE /api/v1/auth/tokens/{id}`
- **THEN** the system responds 401

#### Scenario: Anonymous catalog write
- **WHEN** a client without a token sends `PUT /api/v1/beans/{id}`
- **THEN** the system responds 401

#### Scenario: Foreign token
- **WHEN** a user revokes another user's token
- **THEN** the system responds 404

### Requirement: Who is logged in
`GET /api/v1/me` SHALL return the id and username of the user the token belongs to, and whether they are an admin.

#### Scenario: Own rows
- **WHEN** a client compares the id with the `created_by` of a bean
- **THEN** it knows whether the user added that bean

### Requirement: Credentials of the first admin
A blank `TAZZA_ADMIN_USERNAME` or `TAZZA_ADMIN_PASSWORD` SHALL count as not set, and then no admin is made. A user MUST NOT be created with a blank username or password.

#### Scenario: Blank settings
- **WHEN** the API starts without users, and both settings are there but empty
- **THEN** it serves requests, and there is still no user

### Requirement: Proxies that name the client
When `TAZZA_TRUSTED_PROXIES` has addresses or networks, the configured address header SHALL count only for requests that came from one of them. Where a request came from is the last address in `X-Forwarded-For`, or else that of the connection. Other requests SHALL count for the address where they came from. The API MUST NOT start when the setting cannot be read.

#### Scenario: Login around the tunnel
- **WHEN** only the tunnel is trusted, and a client on the home network sends a different `CF-Connecting-IP` with each login
- **THEN** all of them count for the address of that client

#### Scenario: Login through the tunnel
- **WHEN** only the tunnel is trusted, and it passes on logins of two clients
- **THEN** each counts for the address in the header
