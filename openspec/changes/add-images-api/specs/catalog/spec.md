# Spec Delta

## MODIFIED Requirements

### Requirement: Public catalog reads
The system SHALL let anyone read roasters, beans, grinder models, brewer models, origins, built-in methods and the public images attached to them without a token. All catalog writes MUST require a token.

Status: partial. Origins are not built.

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

### Requirement: Bean model
A Bean SHALL describe a coffee as a product: `origin_country`, process, variety, roast level, optional roaster, free-text `flavor_notes`, `flavor_tags` from the fixed flavour list, an `is_blend` flag, an optional non-unique `barcode` and an optional photo, `image_id`. A Roaster MAY have a `logo_image_id`. Beans are entered manually.

#### Scenario: Barcode lookup
- **WHEN** a client requests `GET /v1/beans?barcode=<code>`
- **THEN** the system returns every bean with that barcode, which may be several or none

#### Scenario: Photo of a bean
- **WHEN** a user adds a bean with the `image_id` of an uploaded photo
- **THEN** reading the bean gives that `image_id`

#### Scenario: Photo that does not exist
- **WHEN** a user adds a bean with the `image_id` of a photo that is unknown or deleted
- **THEN** the system responds 422 and the bean is not stored
