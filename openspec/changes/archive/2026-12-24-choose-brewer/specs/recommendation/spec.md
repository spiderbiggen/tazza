# Spec Delta

## MODIFIED Requirements

### Requirement: Inputs and result
The app SHALL make a recommendation for a bean, user grinder and method, and optionally a user brewer and bag. It SHALL hold a starting setting with its source and the nudge reasoning, and a recipe with its grind range when one matches. A recipe made for that brewer is preferred, and one for another brewer MUST NOT be used. Without a recipe the rest of the recommendation MUST still be given.

#### Scenario: Brewer preference
- **WHEN** a recipe exists for the given brewer and another is generic
- **THEN** the brewer's recipe is returned

#### Scenario: No recipe
- **WHEN** no recipe matches and the latest brew was rated sour
- **THEN** the recommendation holds the nudged setting and its reasoning, without a recipe

#### Scenario: Recipe for another brewer
- **WHEN** the only recipe is for a brewer that is not the given one
- **THEN** the recommendation has no recipe
