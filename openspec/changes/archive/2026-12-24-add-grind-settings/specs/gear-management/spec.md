# Spec Delta

## ADDED Requirements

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
