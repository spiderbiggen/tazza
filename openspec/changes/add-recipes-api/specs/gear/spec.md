# Spec Delta

## MODIFIED Requirements

### Requirement: Brewer units
A brewer model SHALL declare a category (`espresso`, `filter`, `immersion` or `other`) and its temperature control: `none` when the brew temperature is unknown, `fixed` when it has one setting, or `adjustable` when the user chooses it, also with a kettle. A user brewer references a model and carries a nickname and notes. A recipe for a brewer model with control `none` MUST NOT have a water temperature.

#### Scenario: No temperature control
- **WHEN** a client sends a recipe with a water temperature for a brewer with control `none`
- **THEN** the system responds 422

#### Scenario: Kettle
- **WHEN** a client reads the model of the Hario V60 02
- **THEN** its temperature control is `adjustable`
