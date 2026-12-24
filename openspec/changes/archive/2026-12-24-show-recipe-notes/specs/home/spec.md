# Spec Delta

## ADDED Requirements

### Requirement: Words of a recipe
Home SHALL show the temperature in words and the notes of the recommended recipe below its amounts, as far as the recipe has them.

#### Scenario: Temperature in words
- **WHEN** the recipe has no temperature as a number, and "Just off the boil" in words
- **THEN** Home shows "Just off the boil"

#### Scenario: Neither
- **WHEN** the recipe has no temperature in words and no notes
- **THEN** Home shows only the amounts
