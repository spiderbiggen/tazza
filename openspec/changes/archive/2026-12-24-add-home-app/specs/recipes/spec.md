# Spec Delta

## MODIFIED Requirements

### Requirement: Optional temperature
`water_temp_c` MUST be nullable on recipes and brews.

#### Scenario: Missing temperature omitted
- **WHEN** a recipe has no water temperature
- **THEN** a recommendation with that recipe shows no temperature

### Requirement: Bean-specific recipes
A recipe SHALL optionally link to one Bean.

#### Scenario: Preference
- **WHEN** both a bean-specific and a generic recipe exist for the method
- **THEN** the recommendation picks the bean-specific one

#### Scenario: Recipe for another bean
- **WHEN** the only recipe for the method is for another bean
- **THEN** the recommendation has no recipe
