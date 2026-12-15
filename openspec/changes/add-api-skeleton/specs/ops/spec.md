## ADDED Requirements

### Requirement: Health route
The API SHALL expose `GET /v1/health` without a token, returning `{"status":"ok"}` while the service is running.

#### Scenario: Healthy service
- **WHEN** an anonymous client requests `GET /v1/health`
- **THEN** the system responds 200 with `{"status":"ok"}`
