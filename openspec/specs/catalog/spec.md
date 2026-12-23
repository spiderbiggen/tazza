# Catalog Specification

## Purpose
The shared catalog of roasters, beans, and grinder and brewer models that every user reads and extends.

## Requirements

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

### Requirement: Bean model
A Bean SHALL describe a coffee as a product: `origin_country`, process, variety, roast level, optional roaster, free-text `flavor_notes`, `flavor_tags` from the fixed flavour list, an `is_blend` flag and an optional non-unique `barcode`. Beans are entered manually.

#### Scenario: Barcode lookup
- **WHEN** a client requests `GET /v1/beans?barcode=<code>`
- **THEN** the system returns every bean with that barcode, which may be several or none

### Requirement: Catalog ownership and roles
Catalog rows SHALL carry `created_by`. A user with role `admin` MAY edit any shared row. A user with role `user` MAY add rows and edit or delete their own until another user references them.

Status: partial. Creator-or-admin edits are built for beans and roasters; the block once another user's bag or brew references the row is built for beans. Deletes are not built.

#### Scenario: Edit blocked once referenced
- **WHEN** a user edits their own bean after another user's bag references it
- **THEN** the system rejects the edit with 403 and the bean is unchanged

#### Scenario: Only own references
- **WHEN** a user edits their own bean that only their own bags and brews reference
- **THEN** the edit succeeds

#### Scenario: Replace another user's row
- **WHEN** a user without the admin role sends a bean or roaster with the id of one that another user added
- **THEN** the system responds 403 and the row is unchanged

### Requirement: Shopify import
The system SHALL import beans from a Shopify-style `products.json` feed in two steps: a preview that saves nothing, then a commit of the selected items. The importer runs on the server only. A failed import MUST show an error in the preview step and save nothing.

Status: planned.

#### Scenario: Preview saves nothing
- **WHEN** a client posts a feed URL to `POST /v1/imports/shopify`
- **THEN** the system returns a preview and creates no beans

### Requirement: Origin reference
The system SHALL expose a read-only origin lookup (`GET /v1/origins?q=`) backed by a one-time import of the CQI dataset into a reference table.

Status: planned.

#### Scenario: Origin search
- **WHEN** a client requests `GET /v1/origins?q=yirga`
- **THEN** matching origins are returned without any external call

### Requirement: Flavour tags
The system SHALL keep a fixed, seeded list of flavour tags (Fruity, Floral, Sweet, Nutty/Cocoa, Spicy, Roasted) readable at `GET /v1/flavor-tags`. A bean MAY carry any of them, and an unknown tag MUST be rejected with 422.

#### Scenario: Unknown tag
- **WHEN** a client creates a bean with a tag that is not in the list
- **THEN** the system responds 422 and creates nothing

### Requirement: Bean filters
`GET /v1/beans` SHALL accept `roast_level`, `origin_country`, `process` and `flavor_tags` (comma-separated) filters, combined with AND. A bean MUST match `flavor_tags` when it has any of the listed tags.

#### Scenario: Any tag matches
- **WHEN** a client requests `GET /v1/beans?flavor_tags=fruity,roasted`
- **THEN** beans with the fruity tag or the roasted tag are returned

### Requirement: Built-in catalog rows
The system SHALL ship with built-in methods (espresso, pour-over, AeroPress and French press), grinder models, brewer models and a recipe for each built-in method. They have the same ids in every installation and no creator. A method SHALL carry a category of `espresso`, `filter`, `immersion` or `other`.

#### Scenario: New installation
- **WHEN** the API starts on an empty database and a client requests `GET /v1/methods`
- **THEN** it returns espresso as `espresso`, pour-over as `filter`, and AeroPress and French press as `immersion`

#### Scenario: Built-in recipes
- **WHEN** a client requests `GET /v1/recipes` of a new installation
- **THEN** every built-in method has at least one recipe
