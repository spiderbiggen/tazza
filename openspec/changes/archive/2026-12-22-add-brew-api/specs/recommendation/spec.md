# Spec Delta

## ADDED Requirements

### Requirement: Nudge direction and dial
A nudge SHALL use the grinder model's `finer_is` to decide which way is finer. On a `coarse_fine` grinder it SHALL move `fine` and leave `main` as it is, and SHALL only consider brews with the same `main` as the latest one.

Status: planned.

#### Scenario: Lower is finer
- **WHEN** the latest rating is sour at setting 14, on a grinder with a step of 1 where lower is finer
- **THEN** the suggested setting is 13

#### Scenario: Two dials
- **WHEN** the latest rating on a `coarse_fine` grinder is bitter
- **THEN** `fine` moves one step coarser and `main` stays the same
