# Spec Delta

## MODIFIED Requirements

### Requirement: Grinder units
A user grinder SHALL reference a shared grinder model and carry a nickname and `calibrated_at`. Grinder models declare a setting type (`single`, `clicks` or `coarse_fine`), range, step and optional burr tag. Grind settings SHALL be stored as `{ "main": number, "fine": number|null }`.

Status: partial. The API is built; the app does not show grind settings yet.

#### Scenario: Coarse/fine setting
- **WHEN** a grinder model has setting type `coarse_fine`
- **THEN** both `main` and `fine` are used and clients render both

## ADDED Requirements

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
A user SHALL be able to list their own grinders with `GET /v1/me/grinders`, and add or edit one with `PUT /v1/me/grinders/{id}`, with a token. Nickname, `calibrated_at` and notes can be edited; changing the model MUST be rejected with 422. Other users' grinders MUST be reported as not found.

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
- **WHEN** a user edits a grinder that belongs to someone else
- **THEN** the system responds 404
