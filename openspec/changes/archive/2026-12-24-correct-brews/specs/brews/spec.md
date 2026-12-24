# Spec Delta

## ADDED Requirements

### Requirement: Deleting a brew
`DELETE /v1/brews/{id}` SHALL delete one of the caller's brews. A deleted brew SHALL no longer be listed or exported, and a sync SHALL tell that it is deleted.

#### Scenario: Deleted
- **WHEN** a user deletes a brew
- **THEN** the system responds 204 and the brew is no longer listed

#### Scenario: Brew of another user
- **WHEN** a user deletes another user's brew, or one that is already deleted
- **THEN** the system responds 404 and nothing changes

### Requirement: Recipe of a corrected brew
A stored brew SHALL be able to keep its recipe when it is replaced, also when that recipe was deleted or is no longer public.

#### Scenario: Recipe deleted since
- **WHEN** a client corrects a brew whose recipe was deleted after it was logged, and sends the same recipe
- **THEN** the brew is replaced and keeps the recipe
