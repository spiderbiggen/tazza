# Spec Delta

## MODIFIED Requirements

### Requirement: Bottom bar
The app SHALL show a bar at the bottom of its main screens, with an icon and a name for each and the current one marked. It SHALL NOT be shown on forms, detail screens and the login.

#### Scenario: Go to the bags
- **WHEN** the user chooses "Bags" in the catalog
- **THEN** My bags is shown and "Bags" is marked as current

#### Scenario: Open a detail screen
- **WHEN** the user opens a bean from the catalog
- **THEN** the bar is not shown

#### Scenario: Current screen chosen again
- **WHEN** the user chooses the screen that is already shown
- **THEN** nothing changes
