## ADDED Requirements

### Requirement: Wide windows
The admin view SHALL show the rows of the catalog in as many columns as fit, up to three. In a window with room for one it SHALL look like the app.

#### Scenario: Browser on a PC
- **WHEN** the catalog is shown in a window of 1920 dp wide
- **THEN** its rows are in three columns

#### Scenario: Browser on a phone
- **WHEN** the catalog is shown in a window of 400 dp wide
- **THEN** its rows are below each other
