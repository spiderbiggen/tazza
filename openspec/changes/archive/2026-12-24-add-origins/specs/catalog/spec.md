# Spec Delta

## MODIFIED Requirements

### Requirement: Public catalog reads
The system SHALL let anyone read roasters, beans, grinder models, brewer models, origins, built-in methods and the public images attached to them without a token. All catalog writes MUST require a token.

#### Scenario: Anonymous bean lookup
- **WHEN** a client without a token requests `GET /v1/beans/{id}`
- **THEN** the system returns the bean

#### Scenario: Anonymous write rejected
- **WHEN** a client without a token sends `PUT /v1/beans/{id}`
- **THEN** the system responds 401

#### Scenario: Anonymous grinder model lookup
- **WHEN** a client without a token requests `GET /v1/grinders`
- **THEN** the system returns the grinder models

#### Scenario: Anonymous brewer model lookup
- **WHEN** a client without a token requests `GET /v1/brewers`
- **THEN** the system returns the brewer models

### Requirement: Origin reference
The system SHALL expose a read-only origin lookup (`GET /v1/origins?q=`) backed by a one-time import of the CQI dataset into a reference table of countries and their regions. Each word of `q` MUST be in the country or the region, ignoring case and accents. Without `q` every origin SHALL be returned.

#### Scenario: Origin search
- **WHEN** a client requests `GET /v1/origins?q=yirga`
- **THEN** matching origins are returned without any external call

#### Scenario: Name without its accent
- **WHEN** a client requests `GET /v1/origins?q=narino`
- **THEN** the region "Nariño" of Colombia is returned
