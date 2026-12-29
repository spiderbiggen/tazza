# admin-view Specification

## Purpose

The web page to manage the shared catalog: who can use it, and how it differs from the app. The forms are described in `catalog-editing`.

## Requirements

### Requirement: Only for admins
The admin view SHALL ask for a login before it shows anything, unless the browser is still logged in, and SHALL show the catalog only to an admin. Another user SHALL be told so and be able to log out. The API MUST NOT rely on this check.

#### Scenario: Admin
- **WHEN** an admin logs in
- **THEN** the catalog is shown

#### Scenario: Other user
- **WHEN** a user who is not an admin logs in
- **THEN** the page says that it is only for admins and offers to log out

#### Scenario: Reload
- **WHEN** an admin loads the page again within 30 days
- **THEN** the catalog is shown without a login

#### Scenario: Logout without the server
- **WHEN** an admin logs out while the server cannot be reached
- **THEN** the page says that they are still logged in

### Requirement: Managing the catalog
The admin view SHALL let an admin search the catalog, and add, correct and delete its beans, roasters, grinder models and brewer models, and import from a shop. Bags, brews and the user's own gear SHALL NOT be offered, and the catalog SHALL NOT mark beans in the admin's bags or filter on them.

#### Scenario: Correct a bean
- **WHEN** an admin chooses a bean that someone else added
- **THEN** its form opens, with the stored values

#### Scenario: Nothing personal
- **WHEN** the catalog is shown in the admin view
- **THEN** it has no button to add a bag or gear

#### Scenario: Admin with bags
- **WHEN** an admin has an open bag of a bean and opens the catalog in the admin view
- **THEN** the bean is not marked, and there is no filter for the user's bags

### Requirement: Safe page
The page SHALL be served with headers that allow only scripts and requests of its own host, and that keep other sites from showing it in a frame.

#### Scenario: Script of another site
- **WHEN** the page would load a script from another host
- **THEN** the browser refuses it

### Requirement: Wide windows
The admin view SHALL show the rows of the catalog in as many columns as fit, up to three. In a window with room for one it SHALL look like the app.

#### Scenario: Browser on a PC
- **WHEN** the catalog is shown in a window of 1920 dp wide
- **THEN** its rows are in three columns

#### Scenario: Browser on a phone
- **WHEN** the catalog is shown in a window of 400 dp wide
- **THEN** its rows are below each other
