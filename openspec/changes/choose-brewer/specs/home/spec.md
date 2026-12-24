# Spec Delta

## ADDED Requirements

### Requirement: Choice of brewer
With several brewers for the chosen method, Home SHALL let the user choose one. It SHALL start with the one of the latest brew with the method, or else with the first. The recipe and its temperature SHALL be for that brewer, and the log form SHALL start with it. With one or none, Home SHALL NOT mention brewers.

#### Scenario: Two espresso machines
- **WHEN** the user has a Bambino Plus and a Gaggia Classic, and chooses the Bambino Plus
- **THEN** the recipe for the Bambino Plus is shown, without a temperature

#### Scenario: Log with the chosen brewer
- **WHEN** the user logs a brew after choosing the Gaggia Classic
- **THEN** the log form has the Gaggia Classic selected
