# Recipes Specification

## Purpose
Brew recipes as data templates, built-in and personal.

## Requirements

### Requirement: Recipe as data
A recipe SHALL store a name, method, dose, one target weight (water in for filter methods, yield out for espresso), optional water temperature, optional `temp_note`, and optionally a target time, a rest window in days after the roast, and notes. Weights and times MUST be above zero, and a rest window MUST NOT end before it starts. Anything else MUST be rejected with 422. Ratio is derived for display only.

#### Scenario: Scaling
- **WHEN** a recipe is scaled by a factor
- **THEN** dose and target weight are both multiplied by that factor

#### Scenario: Rest window
- **WHEN** a recipe has a rest window from day 7 to day 28
- **THEN** it is returned with the recipe

#### Scenario: Window ends before it starts
- **WHEN** a client sends a recipe with a rest window from day 28 to day 7
- **THEN** the system responds 422 and saves nothing

### Requirement: Optional temperature
`water_temp_c` MUST be nullable on recipes and brews.

Status: partial. Built, except in the recommendation, which does not use recipes yet.

#### Scenario: Missing temperature omitted
- **WHEN** a recipe has no water temperature
- **THEN** a recommendation with that recipe shows no temperature

### Requirement: Structured steps
A recipe SHALL support optional steps of the form `{type, at_s, to_g, note}`, where `type` is `bloom`, `pour`, `wait`, `stir`, `press`, `pre_infuse`, `extract` or `stop`. The weight and the note of a step are optional. Steps MUST be in order of time.

#### Scenario: Bloom step
- **WHEN** a recipe has a step `{type: "bloom", at_s: 0, to_g: 40}`
- **THEN** it is returned in order with the recipe

#### Scenario: Steps out of order
- **WHEN** a client sends a step at 40 seconds before one at 0 seconds
- **THEN** the system responds 422

### Requirement: Visibility
Recipes SHALL be personal by default, with an `is_public` flag (default off) that makes one readable without a token through `GET /v1/recipes`. Only the owner changes a recipe, with `PUT` and `DELETE /v1/me/recipes/{id}`; for anyone else, also an admin, it MUST be reported as not found there. Built-in recipes and methods are always public, read-only and copied to edit. A recipe with one of the user's own methods MUST NOT be public, because others cannot see that method.

#### Scenario: Public recipe
- **WHEN** an owner sets `is_public` on a recipe
- **THEN** an anonymous client can read it but not change it

#### Scenario: Sharing a recipe with an own method
- **WHEN** a client sends a public recipe with one of the user's own methods
- **THEN** the system responds 422 and saves nothing

#### Scenario: Private recipe
- **WHEN** a client without a token requests a recipe that is not public
- **THEN** the system responds 404

#### Scenario: Built-in recipe
- **WHEN** a user replaces or deletes a built-in recipe
- **THEN** the system responds 404 and the recipe is unchanged

### Requirement: Bean-specific recipes
A recipe SHALL optionally link to one Bean.

Status: partial. The link is built; the recommendation does not use recipes yet.

#### Scenario: Preference
- **WHEN** both a bean-specific and a generic recipe exist for the method
- **THEN** the recommendation picks the bean-specific one

### Requirement: Grind ranges
A recipe SHALL optionally hold a grind range per grinder model: the lowest and highest setting of its main dial. A range MUST be inside the range of the grinder and MUST NOT end before it starts, and a grinder MUST have at most one range per recipe. Anything else MUST be rejected with 422.

#### Scenario: Range for a grinder
- **WHEN** a client reads the built-in pour-over recipe
- **THEN** it has a range from 22 to 28 for the Comandante C40 MK4

#### Scenario: Outside the dial
- **WHEN** a client sends a range up to 61 for a grinder that goes from 1 to 60
- **THEN** the system responds 422 and saves nothing

### Requirement: Recipes for a brewer
A recipe SHALL optionally link to one brewer model.

#### Scenario: Recipe for the Bambino Plus
- **WHEN** a client lists the built-in recipes
- **THEN** one of them is for the Bambino Plus and has no water temperature

### Requirement: Own methods
A user SHALL be able to list, add, rename and delete own brew methods with `/v1/me/methods`. They have a name and a category, and are visible to their owner only. An own method can be used in the owner's recipes and brews. Deleting one MUST leave the recipes and brews that use it.

#### Scenario: Add a method
- **WHEN** a user sends a method "Moka pot" of category `other` with a new id
- **THEN** the system responds 201, the method is in their list, and `GET /v1/methods` does not return it

#### Scenario: Method of another user
- **WHEN** a client sends a recipe or a brew with another user's method
- **THEN** the system responds 422, the same as for a method that does not exist

#### Scenario: Built-in method
- **WHEN** a user renames or deletes a built-in method
- **THEN** the system responds 404 and the method is unchanged
