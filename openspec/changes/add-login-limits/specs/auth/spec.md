# Spec Delta

## MODIFIED Requirements

### Requirement: Public surface
Without a token, only catalog reads, public recipes, public images and the health check SHALL be reachable. Token endpoints MUST have stricter rate limits, per client address; above them the API responds 429 with a `Retry-After` header. The address SHALL come from a header only when that header is configured. Uploads MUST have a size limit.

#### Scenario: Personal read
- **WHEN** an anonymous client requests `GET /v1/brews`
- **THEN** the system responds 401

#### Scenario: Guessing passwords
- **WHEN** a client sends its eleventh login within a few seconds
- **THEN** the system responds 429 without checking the password, and a client with another address can still log in

#### Scenario: Made-up address
- **WHEN** no header is configured and a client sends a different `CF-Connecting-IP` with each login
- **THEN** all of them count for the address of its connection
