## ADDED Requirements

### Requirement: Wide windows
In a window of 840 dp or wider, the admin view SHALL show everything a quarter larger than the app does, and the rows of the catalog in as many columns as fit. In a smaller window it SHALL look like the app.

#### Scenario: Browser on a PC
- **WHEN** the catalog is shown in a window of 1920 dp wide
- **THEN** its rows are in three columns

#### Scenario: Browser on a phone
- **WHEN** the catalog is shown in a window of 400 dp wide
- **THEN** its rows are below each other, as large as in the app
