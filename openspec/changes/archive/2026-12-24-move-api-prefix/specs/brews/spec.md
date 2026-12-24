# Spec Delta

## MODIFIED Requirements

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

### Requirement: Deleting a brew
`DELETE /api/v1/brews/{id}` SHALL delete one of the caller's brews. A deleted brew SHALL no longer be listed or exported, and a sync SHALL tell that it is deleted.

#### Scenario: Deleted
- **WHEN** a user deletes a brew
- **THEN** the system responds 204 and the brew is no longer listed

#### Scenario: Brew of another user
- **WHEN** a user deletes another user's brew, or one that is already deleted
- **THEN** the system responds 404 and nothing changes
