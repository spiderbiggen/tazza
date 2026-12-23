# Spec Delta

## MODIFIED Requirements

### Requirement: Brewer units
A brewer model SHALL declare a category (`espresso`, `filter`, `immersion` or `other`) and its temperature control: `none` when the brew temperature is unknown, `fixed` when it has one setting, or `adjustable` when the user chooses it, also with a kettle. A user brewer references a model and carries a nickname and notes.

Status: partial. Built, except recipes, which do not exist yet.

#### Scenario: No temperature control
- **WHEN** a recipe is made for a brewer with control `none`
- **THEN** the recipe has no water temperature

#### Scenario: Kettle
- **WHEN** a client reads the model of the Hario V60 02
- **THEN** its temperature control is `adjustable`

### Requirement: Managing own grinders
A user SHALL be able to list their own grinders with `GET /v1/me/grinders`, add or edit one with `PUT /v1/me/grinders/{id}`, and delete one with `DELETE /v1/me/grinders/{id}`, with a token. Nickname, `calibrated_at` and notes can be edited; changing the model MUST be rejected with 422. Other users' grinders MUST be reported as not found.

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

## ADDED Requirements

### Requirement: Managing own brewers
A user SHALL be able to list their own brewers with `GET /v1/me/brewers`, add or edit one with `PUT /v1/me/brewers/{id}`, and delete one with `DELETE /v1/me/brewers/{id}`, with a token. Changing the model MUST be rejected with 422. Other users' brewers MUST be reported as not found.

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
