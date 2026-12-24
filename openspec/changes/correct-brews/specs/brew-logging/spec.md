# Spec Delta

## ADDED Requirements

### Requirement: Correcting a brew
A brew in the history of a bean or bag SHALL open the log form with its values, without a suggested setting. Saving SHALL replace the brew and keep when it was made. Its bag SHALL be offered also when that is finished. A grinder of the brew that the user no longer has MUST be chosen again.

#### Scenario: Wrong rating
- **WHEN** the user opens a brew that was rated sour, chooses balanced and saves
- **THEN** the same brew is balanced, with its date and other values unchanged

#### Scenario: Finished bag
- **WHEN** the user corrects the time of a brew from a bag that is finished
- **THEN** the brew stays with that bag

#### Scenario: Deleted in the meantime
- **WHEN** the user opens a brew that was deleted on another device
- **THEN** the app says it no longer exists and offers to go back

### Requirement: Deleting a brew
The user SHALL be able to delete a logged brew after confirming it.

#### Scenario: Confirmed
- **WHEN** the user chooses to delete a brew and confirms
- **THEN** the history is shown without it, and its dose is back in what is left of the bag

#### Scenario: Cancelled
- **WHEN** the user chooses to delete a brew and cancels
- **THEN** nothing is deleted
