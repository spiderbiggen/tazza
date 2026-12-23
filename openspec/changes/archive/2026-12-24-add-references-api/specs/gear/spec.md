# Spec Delta

## MODIFIED Requirements

### Requirement: Grind references
A user MAY store per-method anchors and per-bean offsets on a user grinder, via `GET/PUT /v1/me/grinders/{id}/references`. A reference SHALL hold a method, a grind setting inside the range of the grinder, when it was set, and optionally an offset per bean, counted on the dial that a nudge moves. There SHALL be no conversion between grinders.

#### Scenario: Reference stored
- **WHEN** a user saves "espresso is 12 clicks" for a grinder
- **THEN** the reference is returned on later reads for that grinder and method

#### Scenario: Offset for a bean
- **WHEN** a user saves an offset of -2 for a bean with the reference for espresso
- **THEN** it is returned with that reference

## ADDED Requirements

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
