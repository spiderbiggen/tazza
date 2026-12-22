# Spec Delta

## MODIFIED Requirements

### Requirement: Grinder units
A user grinder SHALL reference a shared grinder model and carry a nickname and `calibrated_at`. Grinder models declare a setting type (`single`, `clicks` or `coarse_fine`), range, step and optional burr tag. Grind settings SHALL be stored as `{ "main": number, "fine": number|null }`.

#### Scenario: Coarse/fine setting
- **WHEN** a grinder model has setting type `coarse_fine`
- **THEN** both `main` and `fine` are used and clients render both
