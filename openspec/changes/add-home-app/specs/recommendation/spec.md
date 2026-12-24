# Spec Delta

## MODIFIED Requirements

### Requirement: Inputs and result
The app SHALL make a recommendation for a bean, user grinder and method, and optionally a user brewer and bag. It SHALL hold a starting setting with its source and the nudge reasoning, and a recipe with its grind range when one matches. Recipes made for the user's brewer are preferred. Without a recipe the rest of the recommendation MUST still be given.

Status: partial. Built, except that the user cannot choose a brewer yet; recipes for any brewer they own are preferred.

#### Scenario: Brewer preference
- **WHEN** a recipe exists for the given brewer and another is generic
- **THEN** the brewer's recipe is returned

#### Scenario: No recipe
- **WHEN** no recipe matches and the latest brew was rated sour
- **THEN** the recommendation holds the nudged setting and its reasoning, without a recipe

### Requirement: Setting source order
The starting setting SHALL come from the first available of `last_brew_nudge`, `reference`, `recipe_range_midpoint`, in that order, and the recommendation names the source used. A reference from before the last calibration MUST be ignored, and the offset of the bean, if any, is added to it. The middle of a range SHALL be rounded to a step of the dial. With none available there SHALL be no starting setting.

#### Scenario: No history
- **WHEN** there are no brews and no reference
- **THEN** the setting is the recipe range midpoint

#### Scenario: No source
- **WHEN** there are no brews, no reference and no recipe
- **THEN** no setting is recommended

#### Scenario: Reference with an offset
- **WHEN** the bean has no brews, the reference for the method is 12, and the offset for the bean is -2
- **THEN** the setting is 10, from the reference

#### Scenario: Calibrated after the reference
- **WHEN** the reference was set before the grinder was calibrated
- **THEN** it is not used

#### Scenario: Middle between two steps
- **WHEN** the range is 1 to 30 on a dial with steps of 1
- **THEN** the setting is 16

### Requirement: Freshness
When a bag is given, the recommendation SHALL include a freshness of `ok`, `resting` or `stale`, from the bag's roast date and the recipe's rest window.

#### Scenario: Resting
- **WHEN** the bag is inside the rest window's start
- **THEN** freshness is `resting`
