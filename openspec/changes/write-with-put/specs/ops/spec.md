# Spec Delta

## ADDED Requirements

### Requirement: Writing rows with client-made ids
Rows whose id the client makes SHALL be written with `PUT /v1/<resource>/{id}`, which creates the row (201) or replaces it as a whole (200). `POST` SHALL be used only where the server makes the id. A deleted row MUST NOT be revived and responds 404.

#### Scenario: New id
- **WHEN** a client sends a roaster with an id that does not exist
- **THEN** the system creates it and responds 201

#### Scenario: Repeated request
- **WHEN** a client sends the same request twice
- **THEN** one row exists, and the second response is 200 with the same content

#### Scenario: Field left out
- **WHEN** a client replaces a bean and leaves out its barcode
- **THEN** the bean no longer has a barcode

#### Scenario: Deleted row
- **WHEN** a client sends a row with the id of a deleted one
- **THEN** the system responds 404 and the row stays deleted
