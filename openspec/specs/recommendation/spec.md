# Recommendation Specification

## Purpose
What the app recommends for a bean, grinder and method: a starting grind setting, and a recipe with its grind range when there is one.

## Requirements

### Requirement: Inputs and result
The app SHALL make a recommendation for a bean, user grinder and method, and optionally a user brewer and bag. It SHALL hold a starting setting with its source and the nudge reasoning, and a recipe with its grind range when one matches. Recipes made for the user's brewer are preferred. Without a recipe the rest of the recommendation MUST still be given.

Status: partial. The nudged setting and its reasoning are built for espresso; recipes, brewers and bags do not exist yet.

#### Scenario: Brewer preference
- **WHEN** a recipe exists for the given brewer and another is generic
- **THEN** the brewer's recipe is returned

#### Scenario: No recipe
- **WHEN** no recipe matches and the latest brew was rated sour
- **THEN** the recommendation holds the nudged setting and its reasoning, without a recipe

### Requirement: Setting source order
The starting setting SHALL come from the first available of `last_brew_nudge`, `reference`, `recipe_range_midpoint`, in that order, and the recommendation names the source used. With none available there SHALL be no starting setting.

Status: partial. Only the nudge from the last brew is built, so the source is not named yet.

#### Scenario: No history
- **WHEN** there are no brews and no reference
- **THEN** the setting is the recipe range midpoint

#### Scenario: No source
- **WHEN** there are no brews, no reference and no recipe
- **THEN** no setting is recommended

### Requirement: Nudge computed on read
The nudge SHALL be computed on read from the latest brew for the same bean, user grinder and method: one grinder step finer when it is rated sour, coarser when bitter, unchanged when balanced or not rated. A brew from before the unit's `calibrated_at` MUST be ignored, and a rating of another bean MUST NOT be used. Nothing is stored.

#### Scenario: Sour brew
- **WHEN** the latest rating is sour
- **THEN** the setting moves one step finer

#### Scenario: Balanced brew
- **WHEN** the latest brew at setting 14 is rated balanced
- **THEN** the suggested setting is 14

#### Scenario: Latest brew not rated
- **WHEN** the latest brew has no rating and the one before it was sour
- **THEN** the setting is not nudged

#### Scenario: Calibrated since
- **WHEN** the grinder was calibrated after the latest brew
- **THEN** there is no nudge

#### Scenario: Only another bean
- **WHEN** the bean has no brews and the latest brew of another bean was sour
- **THEN** there is no nudge

### Requirement: Freshness
When a bag is given, the recommendation SHALL include a freshness of `ok`, `resting` or `stale`, from the bag's roast date and the recipe's rest window.

Status: planned.

#### Scenario: Resting
- **WHEN** the bag is inside the rest window's start
- **THEN** freshness is `resting`

### Requirement: Nudge direction and dial
A nudge SHALL use the grinder model's `finer_is` to decide which way is finer. On a `coarse_fine` grinder it SHALL move `fine` and leave `main` as it is.

#### Scenario: Lower is finer
- **WHEN** the latest rating is sour at setting 14, on a grinder with a step of 1 where lower is finer
- **THEN** the suggested setting is 13

#### Scenario: Higher is finer
- **WHEN** the latest rating is sour at setting 14, on a grinder with a step of 1 where higher is finer
- **THEN** the suggested setting is 15

#### Scenario: Two dials
- **WHEN** the latest rating on a `coarse_fine` grinder is bitter
- **THEN** `fine` moves one step coarser and `main` stays the same

### Requirement: Nudge at the end of the dial
A nudge SHALL stay inside the range of the dial it moves. When the dial is already at the end the nudge points to, the setting SHALL stay the same and the recommendation SHALL tell that the end is reached.

#### Scenario: Finest setting
- **WHEN** the latest rating is sour at the finest setting of the grinder
- **THEN** the suggested setting is that same setting, with the message that the grinder cannot go finer

#### Scenario: Less than a step left
- **WHEN** the latest rating is bitter at 59.5, on a grinder that goes to 60 with a step of 1 where higher is coarser
- **THEN** the suggested setting is 60
