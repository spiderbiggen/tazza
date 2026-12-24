# Spec Delta

## ADDED Requirements

### Requirement: References of a corrected brew
A stored brew SHALL be able to keep its grinder, bag, brewer, method and recipe when it is replaced, also when they were deleted or when the recipe is no longer public. Its grind setting MUST still fit the grinder. A deleted one MUST NOT be used for another brew.

#### Scenario: Recipe deleted since
- **WHEN** a client corrects a brew whose recipe was deleted after it was logged, and sends the same recipe
- **THEN** the brew is replaced and keeps the recipe

#### Scenario: Gear deleted since
- **WHEN** a client corrects the score of a brew whose grinder, bag, brewer and method were deleted, and sends the same ones
- **THEN** the brew is replaced and keeps them

#### Scenario: New brew with a deleted grinder
- **WHEN** a client sends a new brew with a deleted grinder
- **THEN** the system responds 422 and saves nothing

## REMOVED Requirements

### Requirement: Recipe of a corrected brew
**Reason**: It goes for everything a brew refers to.
**Migration**: See "References of a corrected brew".
