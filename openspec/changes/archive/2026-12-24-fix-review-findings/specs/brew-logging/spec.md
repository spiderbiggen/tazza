# Spec Delta

## MODIFIED Requirements

### Requirement: Correcting a brew
A brew in the history of a bean or bag SHALL open the log form with its values, without a suggested setting. Saving SHALL replace the brew and keep when it was made. Its bag SHALL be offered also when that is finished. A grinder, bag, brewer or method of the brew that the user no longer has SHALL be offered as a deleted one, and stay with the brew unless the user chooses another. The setting on a deleted grinder MUST stay as it was.

#### Scenario: Wrong rating
- **WHEN** the user opens a brew that was rated sour, chooses balanced and saves
- **THEN** the same brew is balanced, with its date and other values unchanged

#### Scenario: Finished bag
- **WHEN** the user corrects the time of a brew from a bag that is finished
- **THEN** the brew stays with that bag

#### Scenario: Deleted gear
- **WHEN** the user corrects the notes of a brew whose grinder, bag, brewer and method were deleted
- **THEN** the form shows each as deleted, and only the notes of the brew change

#### Scenario: Deleted in the meantime
- **WHEN** the user opens a brew that was deleted on another device
- **THEN** the app says it no longer exists and offers to go back
