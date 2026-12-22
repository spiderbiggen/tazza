# Spec Delta

## MODIFIED Requirements

### Requirement: Optional temperature
`water_temp_c` MUST be nullable on recipes and brews.

Status: planned.

#### Scenario: Missing temperature omitted
- **WHEN** a recipe has no water temperature
- **THEN** a recommendation with that recipe shows no temperature
