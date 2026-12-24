# Spec Delta

## MODIFIED Requirements

### Requirement: Public catalog reads
The system SHALL let anyone read roasters, beans, grinder models, brewer models, origins, built-in methods and the public images attached to them without a token. All catalog writes MUST require a token.

#### Scenario: Anonymous bean lookup
- **WHEN** a client without a token requests `GET /api/v1/beans/{id}`
- **THEN** the system returns the bean

#### Scenario: Anonymous write rejected
- **WHEN** a client without a token sends `PUT /api/v1/beans/{id}`
- **THEN** the system responds 401

#### Scenario: Anonymous grinder model lookup
- **WHEN** a client without a token requests `GET /api/v1/grinders`
- **THEN** the system returns the grinder models

#### Scenario: Anonymous brewer model lookup
- **WHEN** a client without a token requests `GET /api/v1/brewers`
- **THEN** the system returns the brewer models

### Requirement: Bean model
A Bean SHALL describe a coffee as a product: `origin_country`, process, variety, roast level, optional roaster, free-text `flavor_notes`, `flavor_tags` from the fixed flavour list, an `is_blend` flag, an optional non-unique `barcode` and an optional photo, `image_id`. A Roaster MAY have a `logo_image_id`. Beans are entered manually.

#### Scenario: Barcode lookup
- **WHEN** a client requests `GET /api/v1/beans?barcode=<code>`
- **THEN** the system returns every bean with that barcode, which may be several or none

#### Scenario: Photo of a bean
- **WHEN** a user adds a bean with the `image_id` of an uploaded photo
- **THEN** reading the bean gives that `image_id`

#### Scenario: Photo that does not exist
- **WHEN** a user adds a bean with the `image_id` of a photo that is unknown or deleted
- **THEN** the system responds 422 and the bean is not stored

### Requirement: Shopify import
The system SHALL import beans from a Shopify-style `products.json` feed in two steps: a preview that saves nothing, then a commit of the selected items. The importer runs on the server only and needs a token. The preview SHALL have the roaster and what could be read about each bean, and say which products do not look like coffee and which beans the catalog has. A failed import MUST show an error in the preview step and save nothing.

#### Scenario: Preview saves nothing
- **WHEN** a client posts a feed URL to `POST /api/v1/imports/shopify`
- **THEN** the system returns a preview and creates no beans

#### Scenario: Address of a page
- **WHEN** a client posts the address of the shop or of one of its collections
- **THEN** the feed of that shop or collection is read

#### Scenario: Not a Shopify shop
- **WHEN** the address does not lead to a feed
- **THEN** the system responds 422

#### Scenario: Shop does not answer
- **WHEN** the shop refuses the request or cannot be reached
- **THEN** the system responds 502 and says which of the two it was

### Requirement: Origin reference
The system SHALL expose a read-only origin lookup (`GET /api/v1/origins?q=`) backed by a one-time import of the CQI dataset into a reference table of countries and their regions. Each word of `q` MUST be in the country or the region, ignoring case and accents. Without `q` every origin SHALL be returned.

#### Scenario: Origin search
- **WHEN** a client requests `GET /api/v1/origins?q=yirga`
- **THEN** matching origins are returned without any external call

#### Scenario: Name without its accent
- **WHEN** a client requests `GET /api/v1/origins?q=narino`
- **THEN** the region "Nariño" of Colombia is returned

### Requirement: Flavour tags
The system SHALL keep a fixed, seeded list of flavour tags (Fruity, Floral, Sweet, Nutty/Cocoa, Spicy, Roasted) readable at `GET /api/v1/flavor-tags`. A bean MAY carry any of them, and an unknown tag MUST be rejected with 422.

#### Scenario: Unknown tag
- **WHEN** a client creates a bean with a tag that is not in the list
- **THEN** the system responds 422 and creates nothing

### Requirement: Bean filters
`GET /api/v1/beans` SHALL accept `roaster_id`, `roast_level`, `origin_country`, `process` and `flavor_tags` (comma-separated) filters, and a search `q`, combined with AND. A bean MUST match `flavor_tags` when it has any of the listed tags. Each word of `q` MUST be in the name, roaster, origin, process, variety or flavour notes, ignoring case.

#### Scenario: Any tag matches
- **WHEN** a client requests `GET /api/v1/beans?flavor_tags=fruity,roasted`
- **THEN** beans with the fruity tag or the roasted tag are returned

#### Scenario: Search
- **WHEN** a client requests `GET /api/v1/beans?q=kiln+washed`
- **THEN** the washed beans of the roaster "Kiln" are returned

### Requirement: Built-in catalog rows
The system SHALL ship with built-in methods (espresso, pour-over, AeroPress and French press), grinder models, brewer models and a recipe for each built-in method. They have the same ids in every installation and no creator. A method SHALL carry a category of `espresso`, `filter`, `immersion` or `other`.

#### Scenario: New installation
- **WHEN** the API starts on an empty database and a client requests `GET /api/v1/methods`
- **THEN** it returns espresso as `espresso`, pour-over as `filter`, and AeroPress and French press as `immersion`

#### Scenario: Built-in recipes
- **WHEN** a client requests `GET /api/v1/recipes` of a new installation
- **THEN** every built-in method has at least one recipe

### Requirement: Imported beans
`POST /api/v1/imports/shopify/{id}/commit` SHALL save the chosen beans of the caller's own preview, at most 50 at a time, all or none. The roaster SHALL be the existing one with that name, ignoring case, or a new one. The server SHALL download the photo of each bean; a bean whose photo cannot be used is saved without it. Committing the same beans again MUST NOT add them twice.

#### Scenario: Chosen beans
- **WHEN** a user commits two beans of a preview
- **THEN** only those two are added, with their photos, and refer to the roaster

#### Scenario: Existing roaster
- **WHEN** the catalog has "Kiln & Co" and beans are committed for "kiln & co"
- **THEN** they refer to the existing roaster

#### Scenario: Repeated commit
- **WHEN** a client sends the same commit twice
- **THEN** both responses have the same beans, and each is in the catalog once

#### Scenario: Preview that is gone
- **WHEN** a client commits a preview of someone else, or one that was made more than an hour ago
- **THEN** the system responds 404 and saves nothing
