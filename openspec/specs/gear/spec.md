# Personal Gear and Bags Specification

## Purpose
Personal rows: bags of beans, and the user's own grinder and brewer units.

## Requirements

### Requirement: Bag versus bean
A Bag SHALL be one physical purchase of a Bean, holding roast date, purchase date, weight, price and opened and finished dates. Rebuying a coffee MUST add a Bag to the same Bean.

Status: planned.

#### Scenario: Rebuy keeps history
- **WHEN** a user adds a second bag to an existing bean
- **THEN** brews and nudges for that bean include both bags

### Requirement: Grinder units
A user grinder SHALL reference a shared grinder model and carry a nickname and `calibrated_at`. Grinder models declare a setting type (`single`, `clicks` or `coarse_fine`), range, step and optional burr tag. Grind settings SHALL be stored as `{ "main": number, "fine": number|null }`.

Status: planned.

#### Scenario: Coarse/fine setting
- **WHEN** a grinder model has setting type `coarse_fine`
- **THEN** both `main` and `fine` are used and clients render both

### Requirement: Brewer units
A brewer model SHALL declare temperature control as `none`, `fixed` or `adjustable`. A user brewer references a model and carries a nickname.

Status: planned.

#### Scenario: No temperature control
- **WHEN** a recipe is made for a brewer with control `none`
- **THEN** the recipe has no water temperature

### Requirement: Grind references
A user MAY store per-method anchors and per-bean offsets on a user grinder, via `GET/PUT /v1/me/grinders/{id}/references`. There SHALL be no conversion between grinders.

Status: planned.

#### Scenario: Reference stored
- **WHEN** a user saves "espresso is 12 clicks" for a grinder
- **THEN** the reference is returned on later reads for that grinder and method
