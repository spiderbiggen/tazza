# Personal Gear and Bags Specification

## Purpose
Personal rows: bags of beans, and the user's own grinder and brewer units.

## Requirements

### Requirement: Bag versus bean
A Bag SHALL be one physical purchase of a Bean, holding roast date, purchase date, weight, price and opened and finished dates. Only the bean is required. Rebuying a coffee MUST add a Bag to the same Bean.

#### Scenario: Rebuy keeps history
- **WHEN** a user adds a second bag to an existing bean
- **THEN** brews and nudges for that bean include both bags

### Requirement: Grinder units
A user grinder SHALL reference a shared grinder model and carry a nickname and `calibrated_at`. Grinder models declare a setting type (`single`, `clicks` or `coarse_fine`), range, step and optional burr tag. Grind settings SHALL be stored as `{ "main": number, "fine": number|null }`.

#### Scenario: Coarse/fine setting
- **WHEN** a grinder model has setting type `coarse_fine`
- **THEN** both `main` and `fine` are used and clients render both

### Requirement: Brewer units
A brewer model SHALL declare a category (`espresso`, `filter`, `immersion` or `other`) and its temperature control: `none` when the brew temperature is unknown, `fixed` when it has one setting, or `adjustable` when the user chooses it, also with a kettle. A user brewer references a model and carries a nickname and notes. A recipe for a brewer model with control `none` MUST NOT have a water temperature.

#### Scenario: No temperature control
- **WHEN** a client sends a recipe with a water temperature for a brewer with control `none`
- **THEN** the system responds 422

#### Scenario: Kettle
- **WHEN** a client reads the model of the Hario V60 02
- **THEN** its temperature control is `adjustable`

### Requirement: Grind references
A user MAY store per-method anchors and per-bean offsets on a user grinder, via `GET/PUT /api/v1/me/grinders/{id}/references`. A reference SHALL hold a method, a grind setting inside the range of the grinder, when it was set, and optionally an offset per bean, counted on the dial that a nudge moves. There SHALL be no conversion between grinders.

#### Scenario: Reference stored
- **WHEN** a user saves "espresso is 12 clicks" for a grinder
- **THEN** the reference is returned on later reads for that grinder and method

#### Scenario: Offset for a bean
- **WHEN** a user saves an offset of -2 for a bean with the reference for espresso
- **THEN** it is returned with that reference

### Requirement: Finer direction
A grinder model SHALL declare whether a lower or a higher setting is finer, as `finer_is` with the value `lower` or `higher`. On a `coarse_fine` model it applies to both dials.

#### Scenario: Lower is finer
- **WHEN** a client reads the model of the Sage the Smart Grinder Pro
- **THEN** `finer_is` is `lower`

### Requirement: One model per machine
A machine sold under several brands SHALL be one grinder model, with one primary brand and the other names as `aliases`.

#### Scenario: Sage and Breville
- **WHEN** a client lists the grinder models
- **THEN** the Smart Grinder Pro appears once, under Sage, with its Breville name among the aliases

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

### Requirement: Meaning of a step
The step of a grinder model's dial SHALL be the smallest change worth making, in the units shown on the dial. On a grinder with clicks or marks this is usually one of them; a stepless grinder SHALL have a step too. A setting between two steps MUST be accepted when it is inside the range.

#### Scenario: Stepless grinder
- **WHEN** a stepless grinder's dial shows micrometres and its model has a step of 10
- **THEN** one step from 250 is 240 or 260

#### Scenario: Between two steps
- **WHEN** a client sends a brew with setting 14.3 for a grinder that goes from 1 to 60 with a step of 1
- **THEN** the brew is saved with 14.3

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

### Requirement: Valid bags
The weight of a bag MUST be above zero, its price MUST NOT be negative, and it MUST NOT be finished before it was opened. Anything else MUST be rejected with 422.

#### Scenario: Finished before opened
- **WHEN** a client sends a bag opened on 2026-12-10 and finished on 2026-12-09
- **THEN** the system responds 422 and saves nothing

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

### Requirement: Replacing grind references
A `PUT` of grind references SHALL replace all references of the grinder. It MUST hold at most one reference per method and one offset per bean in a reference. Anything invalid MUST be rejected with 422 and change nothing. Other users' grinders MUST be reported as not found.

#### Scenario: Reference left out
- **WHEN** a user saves references without the one for espresso that was stored before
- **THEN** the grinder no longer has a reference for espresso, nor its offsets

#### Scenario: Reference outside the dial
- **WHEN** a client sends a reference of 61 for a grinder that goes from 1 to 60
- **THEN** the system responds 422 and the stored references are unchanged

#### Scenario: References of another user's grinder
- **WHEN** a user reads or replaces the references of a grinder that belongs to someone else
- **THEN** the system responds 404
