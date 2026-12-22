# Recommendation Specification

## Purpose
What the app recommends for a bean, grinder and method: a starting grind setting, and a recipe with its grind range when there is one.

## Requirements

### Requirement: Inputs and response
The endpoint SHALL accept `bean_id`, `user_grinder_id`, `method_id`, and optionally `user_brewer_id` and `bag_id`, and return the recipe, grind range, starting setting, a `source` and the nudge reasoning. Recipes made for the user's brewer are preferred.

Status: planned.

#### Scenario: Brewer preference
- **WHEN** a recipe exists for the given brewer and another is generic
- **THEN** the brewer's recipe is returned

### Requirement: Setting source order
The starting setting SHALL come from the first available of `last_brew_nudge`, `reference`, `recipe_range_midpoint`, in that order, and the response names the source used.

Status: planned.

#### Scenario: No history
- **WHEN** there are no brews and no reference
- **THEN** the setting is the recipe range midpoint

### Requirement: Nudge computed on read
The nudge SHALL be computed on read from the last few brews for the same bean, user grinder and method: one grinder step finer when the latest rating is sour, coarser when bitter, unchanged when balanced. Brews before the unit's `calibrated_at` MUST be ignored. Nothing is stored.

Status: planned.

#### Scenario: Sour brew
- **WHEN** the latest rating is sour
- **THEN** the setting moves one step finer

### Requirement: Freshness
When `bag_id` is given, the response SHALL include `freshness` of `ok`, `resting` or `stale`, from the bag's roast date and the recipe's rest window.

Status: planned.

#### Scenario: Resting
- **WHEN** the bag is inside the rest window's start
- **THEN** freshness is `resting`

### Requirement: Nudge direction and dial
A nudge SHALL use the grinder model's `finer_is` to decide which way is finer. On a `coarse_fine` grinder it SHALL move `fine` and leave `main` as it is, and SHALL only consider brews with the same `main` as the latest one.

Status: planned.

#### Scenario: Lower is finer
- **WHEN** the latest rating is sour at setting 14, on a grinder with a step of 1 where lower is finer
- **THEN** the suggested setting is 13

#### Scenario: Two dials
- **WHEN** the latest rating on a `coarse_fine` grinder is bitter
- **THEN** `fine` moves one step coarser and `main` stays the same
