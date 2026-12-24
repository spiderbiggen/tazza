# Spec Delta

## MODIFIED Requirements

### Requirement: Public catalog reads
The system SHALL let anyone read roasters, beans, grinder models, brewer models, origins, built-in methods and the public images attached to them without a token. All catalog writes MUST require a token.

Status: partial. Roasters, beans, grinder and brewer models and built-in methods are built; origins and images are not.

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

### Requirement: Built-in catalog rows
The system SHALL ship with built-in methods (espresso, pour-over, AeroPress and French press), grinder models and brewer models. They have the same ids in every installation and no creator. A method SHALL carry a category of `espresso`, `filter`, `immersion` or `other`.

#### Scenario: New installation
- **WHEN** the API starts on an empty database and a client requests `GET /v1/methods`
- **THEN** it returns espresso as `espresso`, pour-over as `filter`, and AeroPress and French press as `immersion`
