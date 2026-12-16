# Auth Specification

## Purpose
Per-device bearer tokens tied to a user, with admin and user roles.

## Requirements

### Requirement: Device tokens
`POST /v1/auth/tokens` SHALL issue a bearer token per device, tied to a user. Tokens MUST be stored hashed. `DELETE /v1/auth/tokens/{id}` revokes one token.

Status: planned.

#### Scenario: Revocation
- **WHEN** a token is revoked
- **THEN** requests using it respond 401

### Requirement: Roles
Each user SHALL have role `admin` or `user`. No finer roles exist.

Status: planned.

#### Scenario: Admin edit
- **WHEN** an admin edits a shared row created by another user
- **THEN** the edit succeeds

### Requirement: Public surface
Without a token, only catalog reads, public recipes, public images and the health check SHALL be reachable. Token endpoints MUST have stricter rate limits; uploads MUST have a size limit.

Status: planned.

#### Scenario: Personal read
- **WHEN** an anonymous client requests `GET /v1/brews`
- **THEN** the system responds 401
