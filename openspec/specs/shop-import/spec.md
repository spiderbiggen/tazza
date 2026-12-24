# shop-import Specification

## Purpose

How the app adds the beans of a roaster's Shopify shop to the shared catalog.

## Requirements

### Requirement: Read a shop
The user SHALL enter the address of a shop or of one of its collections, after which the app SHALL show the name of the roaster and the coffees it sells with what is known about each. Products that do not look like coffee SHALL be hidden until the user asks for them. When the shop has more products than were read, the app SHALL say so. Nothing SHALL be saved by reading a shop.

#### Scenario: Shop with other products
- **WHEN** a shop sells ten coffees and a mug
- **THEN** the ten coffees are shown, with the offer to show one other product

#### Scenario: Not a Shopify shop
- **WHEN** the address does not lead to a Shopify shop
- **THEN** the app says so and the address can be changed

#### Scenario: Shop that refuses
- **WHEN** the shop refuses the request or does not answer
- **THEN** the app says that this shop could not be read

### Requirement: Choose and add beans
The user SHALL choose which beans to add, at most 50 at once, and SHALL be able to choose all when that fits. A bean that the catalog has SHALL be marked and SHALL NOT be offered. The user SHALL be able to correct the name of the roaster. After adding, the catalog SHALL be shown with the new beans.

#### Scenario: Add two beans
- **WHEN** the user chooses two beans and adds them
- **THEN** the catalog is shown, with those beans of that roaster

#### Scenario: Bean in the catalog
- **WHEN** the catalog has a bean of this roaster with the same name
- **THEN** its row says so and it cannot be chosen

#### Scenario: Adding fails
- **WHEN** the server cannot be reached while adding
- **THEN** the app says so and keeps the choice, and trying again adds nothing twice

#### Scenario: Preview is gone
- **WHEN** the server no longer has what it read
- **THEN** the app says that the shop has to be read again
