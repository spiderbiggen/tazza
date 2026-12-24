# Spec Delta

## ADDED Requirements

### Requirement: Changing the recommended recipe
Home SHALL open the recommended recipe in the recipe form: a built-in one as a copy, and an own one to correct it. Without a recipe it SHALL offer to add one for the chosen method. It SHALL also lead to all recipes.

#### Scenario: Adapted recipe
- **WHEN** the user adapts the recommended built-in recipe and saves it with 20 g of coffee
- **THEN** Home recommends the copy with 20 g

#### Scenario: No recipe
- **WHEN** there is no recipe for the chosen method and the user adds one
- **THEN** the form starts with that method
