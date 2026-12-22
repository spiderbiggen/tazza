# Spec Delta

## ADDED Requirements

### Requirement: Grind suggestion on the bean screen
The bean detail screen SHALL show the suggested grind setting for the next espresso, with the last setting, its rating and the change as the reason. It SHALL be for the grinder of the latest espresso with the bean, and SHALL only be shown when that espresso is rated and gives a nudge. A failure to work out the suggestion SHALL NOT hide the bean or its brews.

#### Scenario: Sour espresso
- **WHEN** the latest espresso with the bean was sour at 14, on a grinder with a step of 1 where lower is finer
- **THEN** the screen suggests 13 and tells that it is one step finer because the last one at 14 was sour

#### Scenario: Balanced espresso
- **WHEN** the latest espresso with the bean was balanced at 14
- **THEN** the screen suggests to stay at 14

#### Scenario: Nothing to go on
- **WHEN** the user is logged out, the bean has no espresso yet, or the latest one is not rated
- **THEN** no suggestion is shown

#### Scenario: After saving
- **WHEN** the user saves an espresso rated bitter and returns to the bean
- **THEN** the suggestion is based on that espresso

#### Scenario: Grinder data fails to load
- **WHEN** the brews load but the grinders do not
- **THEN** the brews are shown without a suggestion

### Requirement: Grind suggestion in the log form
The form SHALL offer the suggested setting for the chosen grinder when it differs from the last used one, and SHALL fill it in only when the user takes it. The form MUST still start with the last used setting.

#### Scenario: Suggestion offered
- **WHEN** the form opens and the latest espresso with this bean and grinder was sour at 14
- **THEN** the grind setting is 14 and the form offers 13

#### Scenario: Suggestion taken
- **WHEN** the user takes the offered setting of 13
- **THEN** the grind setting is 13, every other value is unchanged, and the offer is gone

#### Scenario: Suggestion ignored
- **WHEN** the user saves without taking the suggestion
- **THEN** the brew is stored with the setting in the form

#### Scenario: Another grinder
- **WHEN** the user chooses another grinder
- **THEN** the form offers the suggestion for that grinder, or none

#### Scenario: No change suggested
- **WHEN** the latest espresso was balanced, or the grinder is at the end of its dial
- **THEN** the form offers nothing
