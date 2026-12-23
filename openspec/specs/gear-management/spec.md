# gear-management Specification

## Purpose

How the user sees and changes the grinders and brewers they own from the app. The rows themselves are part of `gear`, and adding new ones is part of `data-entry`.

## Requirements

### Requirement: Gear screen
The app SHALL have a Gear screen among its main screens, with the user's grinders and brewers under a heading each. Each SHALL show its nickname, or else its model, and what is known of the model: the range of a grinder's dials, and the type and temperature control of a brewer. Each part SHALL offer to add one.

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
