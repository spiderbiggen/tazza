## MODIFIED Requirements

### Requirement: Choosing what to brew
Home SHALL let the user choose one of their open bags and a brew method, built in or their own. It SHALL start with the bag and method of the latest brew, or else with the first ones. The choice SHALL be kept while the app is used, on Android also when the system ends it.

#### Scenario: Latest brew
- **WHEN** the latest brew was an espresso from a bag that is still open
- **THEN** Home starts with that bag and espresso

#### Scenario: Another method
- **WHEN** the user chooses "Pour-over"
- **THEN** the recipe and grind setting are those for pour-over, without loading

#### Scenario: No open bags
- **WHEN** the user has no open bags
- **THEN** Home says so and offers to add one

### Requirement: Latest brews
Home SHALL show the three latest brews with the bean, the day, the method and the score, and open the one that is chosen.

#### Scenario: Open a brew
- **WHEN** the user chooses a brew
- **THEN** that brew is shown, and it can be corrected

#### Scenario: Back from a brew
- **WHEN** the user goes back from it
- **THEN** Home is shown
