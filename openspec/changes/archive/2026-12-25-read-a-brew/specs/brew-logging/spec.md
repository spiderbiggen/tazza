## MODIFIED Requirements

### Requirement: Correcting a brew
The screen of a brew SHALL offer to correct it, in the log form with its values, without a suggested setting. Saving SHALL replace the brew and keep when it was made. Its bag SHALL be offered also when that is finished. A grinder, bag, brewer or method of the brew that the user no longer has SHALL be offered as a deleted one, and stay with the brew unless the user chooses another. The setting on a deleted grinder MUST stay as it was.

#### Scenario: Wrong rating
- **WHEN** the user corrects a brew that was rated sour, chooses balanced and saves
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

## ADDED Requirements

### Requirement: Reading a brew
A brew on Home or in the history of a bean or bag SHALL open a screen that shows, read-only, its bean, when it was made, the score, the dose, the yield or water, the ratio, the time, the method, brewer, grinder, setting, temperature and bag, and the taste, tags and notes. What was not logged SHALL be left out, and what the user no longer has SHALL be shown as deleted.

#### Scenario: Look up a setting
- **WHEN** the user opens a brew
- **THEN** its values are shown without fields to type in

#### Scenario: Corrected
- **WHEN** the user corrects the brew from this screen and saves
- **THEN** the screen shows the new values

#### Scenario: Deleted
- **WHEN** the user deletes the brew from the form
- **THEN** the screen that the brew was opened from is shown
