# Spec Delta

## ADDED Requirements

### Requirement: Imported beans
`POST /v1/imports/shopify/{id}/commit` SHALL save the chosen beans of the caller's own preview, at most 50 at a time, all or none. The roaster SHALL be the existing one with that name, ignoring case, or a new one. The server SHALL download the photo of each bean; a bean whose photo cannot be used is saved without it. Committing the same beans again MUST NOT add them twice.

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

### Requirement: Addresses to import from
The server SHALL only request a feed or photo over HTTPS from a host name whose address is public, also after a redirect, and SHALL limit the size and time of each request. It MUST NOT tell whether a private address exists.

#### Scenario: Address in the home network
- **WHEN** a user enters an address that leads to a private, local or loopback address
- **THEN** no request is made to it, and the response is the one for a shop that cannot be reached

## MODIFIED Requirements

### Requirement: Shopify import
The system SHALL import beans from a Shopify-style `products.json` feed in two steps: a preview that saves nothing, then a commit of the selected items. The importer runs on the server only and needs a token. The preview SHALL have the roaster and what could be read about each bean, and say which products do not look like coffee and which beans the catalog has. A failed import MUST show an error in the preview step and save nothing.

#### Scenario: Preview saves nothing
- **WHEN** a client posts a feed URL to `POST /v1/imports/shopify`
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
