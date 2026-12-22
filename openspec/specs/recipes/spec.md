# Recipes Specification

## Purpose
Brew recipes as data templates, built-in and personal.

## Requirements

### Requirement: Recipe as data
A recipe SHALL store method, dose, one target weight (water in for filter methods, yield out for espresso), optional water temperature, optional `temp_note`, target time, optional rest window and notes. Ratio is derived for display only.

Status: planned.

#### Scenario: Scaling
- **WHEN** a recipe is scaled by a factor
- **THEN** dose and target weight are both multiplied by that factor

### Requirement: Optional temperature
`water_temp_c` MUST be nullable on recipes and brews.

Status: planned.

#### Scenario: Missing temperature omitted
- **WHEN** a recipe has no water temperature
- **THEN** a recommendation with that recipe shows no temperature

### Requirement: Structured steps
A recipe SHALL support optional steps of the form `{type, at_s, to_g, note}`.

Status: planned.

#### Scenario: Bloom step
- **WHEN** a recipe has a step `{type: "bloom", at_s: 0, to_g: 40}`
- **THEN** it is returned in order with the recipe

### Requirement: Visibility
Recipes SHALL be personal by default, with an `is_public` flag (default off) that makes one readable without a token. Only the owner changes a recipe. Built-in recipes and methods are always public, read-only and copied to edit. Custom methods are personal.

Status: planned.

#### Scenario: Public recipe
- **WHEN** an owner sets `is_public` on a recipe
- **THEN** an anonymous client can read it but not change it

### Requirement: Bean-specific recipes
A recipe SHALL optionally link to one Bean.

Status: planned.

#### Scenario: Preference
- **WHEN** both a bean-specific and a generic recipe exist for the method
- **THEN** the recommendation picks the bean-specific one
