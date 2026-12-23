# Spec Delta

## MODIFIED Requirements

### Requirement: Public surface
Without a token, only catalog reads, public recipes, public images and the health check SHALL be reachable. Token endpoints MUST have stricter rate limits; uploads MUST have a size limit.

Status: partial. Catalog reads, public recipes and the health check are public; rate limits on token endpoints, public images and the upload size limit are not built.

#### Scenario: Personal read
- **WHEN** an anonymous client requests `GET /v1/brews`
- **THEN** the system responds 401
