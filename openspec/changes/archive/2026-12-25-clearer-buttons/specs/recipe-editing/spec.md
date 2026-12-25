## MODIFIED Requirements

### Requirement: Recipe list
The app SHALL have a screen with the user's own recipes and the built-in ones under a heading each. Each recipe SHALL show its method and amounts, and the bean or brewer it is for. The screen SHALL offer to add a recipe beside the heading of the own ones.

#### Scenario: Recipe for a brewer
- **WHEN** the list has the recipe for the Bambino Plus
- **THEN** it says that the recipe is for that brewer

#### Scenario: No own recipes
- **WHEN** the user has no recipes
- **THEN** the screen says so, and shows the built-in ones
