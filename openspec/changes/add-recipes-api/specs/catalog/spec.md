# Spec Delta

## MODIFIED Requirements

### Requirement: Built-in catalog rows
The system SHALL ship with built-in methods (espresso, pour-over, AeroPress and French press), grinder models, brewer models and a recipe for each built-in method. They have the same ids in every installation and no creator. A method SHALL carry a category of `espresso`, `filter`, `immersion` or `other`.

#### Scenario: New installation
- **WHEN** the API starts on an empty database and a client requests `GET /v1/methods`
- **THEN** it returns espresso as `espresso`, pour-over as `filter`, and AeroPress and French press as `immersion`

#### Scenario: Built-in recipes
- **WHEN** a client requests `GET /v1/recipes` of a new installation
- **THEN** every built-in method has at least one recipe
