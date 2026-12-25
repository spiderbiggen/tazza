## MODIFIED Requirements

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
