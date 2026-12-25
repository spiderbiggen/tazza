# gear-management Specification

## Purpose

How the user sees and changes the grinders and brewers they own from the app. The rows themselves are part of `gear`, and adding new ones is part of `data-entry`.

## Requirements

### Requirement: Gear screen
The app SHALL have a Gear screen among its main screens, with the user's grinders and brewers under a heading each. Each SHALL show its nickname, or else its model, and what is known of the model: the range of a grinder's dials, and the type and temperature control of a brewer. Each part SHALL offer to add one beside its heading.

#### Scenario: Nickname
- **WHEN** the user has a Sage the Smart Grinder Pro with the nickname "Kitchen"
- **THEN** it is shown as "Kitchen", with the model below it

#### Scenario: No brewers
- **WHEN** the user has a grinder and no brewers
- **THEN** the grinder is shown, and the brewers part says there are none and offers to add one

#### Scenario: Unknown temperature
- **WHEN** the user has a Bambino Plus
- **THEN** it is shown as an espresso brewer of which the temperature is not known

### Requirement: Correcting gear
The user SHALL be able to change the nickname and notes of an own grinder or brewer. The model SHALL be shown and MUST NOT be changeable. The form SHALL start with the stored values, and what it does not show SHALL stay as it is.

#### Scenario: Another nickname
- **WHEN** the user changes the nickname of a grinder and saves
- **THEN** the Gear screen shows the new nickname, and the calibration time is unchanged

#### Scenario: Gone in the meantime
- **WHEN** the user opens a grinder that was deleted on another device
- **THEN** the app says it is no longer there and offers to go back

### Requirement: Recording moved burrs
The form of an own grinder SHALL offer to record that the burrs were moved, and SHALL explain that earlier settings then no longer count. Saving it SHALL store the current time as the calibration time.

#### Scenario: Burrs moved
- **WHEN** the user turns on that the burrs were moved and saves
- **THEN** the grinder is calibrated at that time, and the next log form does not start with an earlier setting

#### Scenario: Calibrated before
- **WHEN** the user opens a grinder that was calibrated on 2 December 2026
- **THEN** the form says since when its settings count

### Requirement: Deleting gear
The user SHALL be able to delete an own grinder or brewer after confirming it. The app SHALL say that its brews stay.

#### Scenario: Confirmed
- **WHEN** the user chooses to delete a brewer and confirms
- **THEN** the Gear screen is shown without it

#### Scenario: Cancelled
- **WHEN** the user chooses to delete a brewer and cancels
- **THEN** nothing is deleted

### Requirement: Grind settings of a grinder
Each grinder on the Gear screen SHALL offer its grind settings: for each method the range that the recipes give for its model, if any, and the user's usual setting. The user SHALL be able to set, change and remove a usual setting, on every dial of the grinder and inside its range. A new one SHALL start in the middle of the range, or else of the dial. Settings from before the burrs were moved SHALL be shown as not set.

#### Scenario: Usual setting for espresso
- **WHEN** the user sets 12 as the usual setting for espresso on a grinder and saves
- **THEN** Home starts at 12 for a bean without brews on that grinder

#### Scenario: Range of a method
- **WHEN** two recipes for pour-over give 22 to 26 and 24 to 28 for the grinder's model
- **THEN** the range for pour-over is 22 to 28

#### Scenario: Another method changed
- **WHEN** the user changes the setting for espresso and leaves the one for pour-over
- **THEN** the one for pour-over keeps when it was set and its offsets per bean

#### Scenario: Outside the dial
- **WHEN** the user types 61 for a dial that goes from 1 to 60
- **THEN** it is marked as wrong and cannot be saved

#### Scenario: Without the server
- **WHEN** the server cannot be reached and the user saves a usual setting on Android
- **THEN** the setting is used right away, and sent once the server can be reached

### Requirement: Offsets per bean
Below a usual setting the app SHALL list the beans of the user's open bags with how far each is from it, and let the user lower and raise that in steps of the dial that a nudge moves. The resulting setting MUST stay on that dial. Offsets of other beans SHALL stay as they are, and removing the usual setting removes its offsets.

#### Scenario: Finer for one bean
- **WHEN** the usual setting for espresso is 12 and the user lowers it by 2 for a bean that has no brews yet
- **THEN** Home starts at 10 for that bean, and at 12 for others

#### Scenario: End of the dial
- **WHEN** the usual setting with the offset is the lowest of the dial
- **THEN** it cannot be lowered further

#### Scenario: Finished bag
- **WHEN** a bean without an open bag has an offset and the user changes that of another bean
- **THEN** the offset of the first bean is still stored
