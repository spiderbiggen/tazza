## MODIFIED Requirements

### Requirement: Bean model
A Bean SHALL describe a coffee as a product: `origin_country`, process, variety, roast level, optional roaster, free-text `flavor_notes`, `flavor_tags` from the fixed flavour list, an `is_blend` flag and an optional non-unique `barcode`. Beans are entered manually.

#### Scenario: Barcode lookup
- **WHEN** a client requests `GET /v1/beans?barcode=<code>`
- **THEN** the system returns every bean with that barcode, which may be several or none

## ADDED Requirements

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
