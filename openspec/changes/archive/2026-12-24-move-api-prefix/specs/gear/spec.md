# Spec Delta

## MODIFIED Requirements

### Requirement: Grind references
A user MAY store per-method anchors and per-bean offsets on a user grinder, via `GET/PUT /api/v1/me/grinders/{id}/references`. A reference SHALL hold a method, a grind setting inside the range of the grinder, when it was set, and optionally an offset per bean, counted on the dial that a nudge moves. There SHALL be no conversion between grinders.

#### Scenario: Reference stored
- **WHEN** a user saves "espresso is 12 clicks" for a grinder
- **THEN** the reference is returned on later reads for that grinder and method

#### Scenario: Offset for a bean
- **WHEN** a user saves an offset of -2 for a bean with the reference for espresso
- **THEN** it is returned with that reference

### Requirement: Managing own grinders
A user SHALL be able to list their own grinders with `GET /api/v1/me/grinders`, add or edit one with `PUT /api/v1/me/grinders/{id}`, and delete one with `DELETE /api/v1/me/grinders/{id}`, with a token. Nickname, `calibrated_at` and notes can be edited; changing the model MUST be rejected with 422. Other users' grinders MUST be reported as not found.

#### Scenario: Add a grinder
- **WHEN** a user sends a grinder with an existing model and a new id
- **THEN** the system responds 201 and the grinder is in their list

#### Scenario: Record a calibration
- **WHEN** a user sets `calibrated_at` on their grinder
- **THEN** later reads return it, and existing brews are unchanged

#### Scenario: Change the model
- **WHEN** a user sends their existing grinder with another model
- **THEN** the system responds 422 and the grinder is unchanged

#### Scenario: Another user's grinder
- **WHEN** a user edits or deletes a grinder that belongs to someone else
- **THEN** the system responds 404

#### Scenario: Delete a grinder
- **WHEN** a user deletes a grinder that has brews
- **THEN** the system responds 204, the grinder is no longer listed, and its brews are unchanged

### Requirement: Managing own bags
A user SHALL be able to list their own bags with `GET /api/v1/bags`, optionally of one bean, the latest roast date first and bags without one last. They SHALL be able to add or replace one with `PUT /api/v1/bags/{id}` and delete one with `DELETE /api/v1/bags/{id}`. Every bag endpoint SHALL need a token and SHALL only reach the caller's own bags, also for an admin.

#### Scenario: Add a bag
- **WHEN** a user sends a bag with an existing bean and a new id
- **THEN** the system responds 201 and the bag is in their list

#### Scenario: Another bean
- **WHEN** a user sends their existing bag with another bean
- **THEN** the system responds 422 and the bag is unchanged

#### Scenario: Another user's bag
- **WHEN** a user replaces or deletes a bag that belongs to someone else
- **THEN** the system responds 404 and the bag is unchanged

#### Scenario: Delete a bag
- **WHEN** a user deletes a bag that has brews
- **THEN** the system responds 204, the bag is no longer listed, and its brews are unchanged

### Requirement: Managing own brewers
A user SHALL be able to list their own brewers with `GET /api/v1/me/brewers`, add or edit one with `PUT /api/v1/me/brewers/{id}`, and delete one with `DELETE /api/v1/me/brewers/{id}`, with a token. Changing the model MUST be rejected with 422. Other users' brewers MUST be reported as not found.

#### Scenario: Add a brewer
- **WHEN** a user sends a brewer with an existing model and a new id
- **THEN** the system responds 201 and the brewer is in their list

#### Scenario: Change the brewer model
- **WHEN** a user sends their existing brewer with another model
- **THEN** the system responds 422 and the brewer is unchanged

#### Scenario: Another user's brewer
- **WHEN** a user edits or deletes a brewer that belongs to someone else
- **THEN** the system responds 404

#### Scenario: Delete a brewer
- **WHEN** a user deletes a brewer that has brews
- **THEN** the system responds 204, the brewer is no longer listed, and its brews are unchanged
