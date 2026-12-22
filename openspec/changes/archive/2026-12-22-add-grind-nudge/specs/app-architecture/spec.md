# Spec Delta

## ADDED Requirements

### Requirement: Logic on personal data runs in the app
What is derived from the user's own data, such as a grind suggestion, SHALL be computed in the app's `domain` module from data the repositories provide, without a request of its own. The API SHALL store, validate and sync that data and SHALL NOT offer endpoints for such derived values. Catalog lookups, imports, image processing and exports stay on the server.

#### Scenario: Grind suggestion
- **WHEN** the brews, grinders and methods are available to the app
- **THEN** it works out the suggestion without asking the server for one
