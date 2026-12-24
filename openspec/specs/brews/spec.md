# Brew Log Specification

## Purpose
The brew log: the data that cannot be recreated, and the input to grind nudges.

## Requirements

### Requirement: Logging a brew
A brew SHALL record when it was made, the bean, user grinder, method, grind setting and actual dose. It MAY also record a bag, user brewer, recipe, yield out, water in, temperature, time, a rating of `sour`, `balanced` or `bitter`, a 1-5 score, taste tags and notes. `PUT /api/v1/brews/{id}` creates or replaces one.

#### Scenario: Log without a bag
- **WHEN** a client sends a brew with no `bag_id`
- **THEN** the brew is saved

#### Scenario: Log without results
- **WHEN** a client sends a brew without yield, water, time, rating or score
- **THEN** the brew is saved

#### Scenario: Missing dose
- **WHEN** a client sends a brew without a dose, or with one that is not above zero
- **THEN** the system responds 422 and saves nothing

#### Scenario: Same brew sent twice
- **WHEN** a client sends a brew again with the same id and another yield
- **THEN** one brew is stored, with the new yield

### Requirement: Filtering
`GET /api/v1/brews` SHALL filter by bean, grinder, method and date range.

#### Scenario: By bean
- **WHEN** a client filters by `bean_id`
- **THEN** only that bean's brews are returned

#### Scenario: By date range
- **WHEN** a client filters with `from` and `to`
- **THEN** brews made at or after `from` and before `to` are returned

### Requirement: Brews are personal
Every brew endpoint SHALL need a token and SHALL only reach the caller's own brews, also for an admin. Brews are listed newest first.

#### Scenario: Another user's brews
- **WHEN** a user lists brews and another user has logged some
- **THEN** only the caller's own brews are returned

#### Scenario: Anonymous request
- **WHEN** a client without a token sends or lists brews
- **THEN** the system responds 401

#### Scenario: Replace another user's brew
- **WHEN** a user sends a brew with the id of another user's brew
- **THEN** the system responds 404 and that brew is unchanged

### Requirement: Valid references and settings
A brew SHALL refer to an existing bean, to a built-in method or one of the caller's own, and to one of the caller's own grinders. A bag, when given, MUST be one of the caller's own and of the same bean. A brewer, when given, MUST be one of the caller's own. A recipe, when given, MUST be one of the caller's own or a public one. Its grind setting MUST be inside the grinder model's range, with a fine value exactly when the model is `coarse_fine`. Anything else MUST be rejected with 422.

#### Scenario: Grinder of another user
- **WHEN** a client sends a brew with another user's grinder
- **THEN** the system responds 422, the same as for a grinder that does not exist

#### Scenario: Setting out of range
- **WHEN** a client sends setting 61 for a grinder that goes from 1 to 60
- **THEN** the system responds 422 and saves nothing

#### Scenario: Missing fine value
- **WHEN** a client sends only `main` for a `coarse_fine` grinder
- **THEN** the system responds 422

#### Scenario: Bag of another bean
- **WHEN** a client sends a brew with a bag that holds another bean
- **THEN** the system responds 422 and saves nothing

#### Scenario: Brewer of another user
- **WHEN** a client sends a brew with another user's brewer
- **THEN** the system responds 422, the same as for a brewer that does not exist

#### Scenario: Private recipe of another user
- **WHEN** a client sends a brew with another user's recipe that is not public
- **THEN** the system responds 422, the same as for a recipe that does not exist

### Requirement: Deleting a brew
`DELETE /api/v1/brews/{id}` SHALL delete one of the caller's brews. A deleted brew SHALL no longer be listed or exported, and a sync SHALL tell that it is deleted.

#### Scenario: Deleted
- **WHEN** a user deletes a brew
- **THEN** the system responds 204 and the brew is no longer listed

#### Scenario: Brew of another user
- **WHEN** a user deletes another user's brew, or one that is already deleted
- **THEN** the system responds 404 and nothing changes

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
