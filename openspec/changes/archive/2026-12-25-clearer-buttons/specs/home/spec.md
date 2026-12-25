## MODIFIED Requirements

### Requirement: Logging from Home
Home SHALL offer to start a timer for the recommended recipe, and to log a brew with the chosen bag and method without one. Both SHALL be next to each other, in the same place for every method.

#### Scenario: Start a brew
- **WHEN** the user has chosen pour-over and starts the brew
- **THEN** the timer for the recommended recipe is shown

#### Scenario: Log an espresso
- **WHEN** the user has chosen a bag and espresso, and logs a brew
- **THEN** the log form opens for that bag

#### Scenario: Log a pour-over
- **WHEN** the user has chosen pour-over and logs a brew
- **THEN** the log form opens for pour-over with the recommended values

### Requirement: Amount of coffee
Home SHALL let the user make the recommended recipe with less or more coffee, in steps of 1 g, with a stepper around the amount. The water or yield and the weights of the steps SHALL be multiplied by the same factor, rounded to 0.1 g, and the timer and the log form SHALL use them. The stored recipe, its times and its temperature MUST NOT change. The amount SHALL count until the recipe is changed, and SHALL survive the system ending the app.

#### Scenario: Bigger cup
- **WHEN** the recipe has 15 g of coffee and 250 g of water, and the user asks for 18 g of coffee
- **THEN** Home shows 300 g of water, and a pour up to 150 g becomes one up to 180 g in the timer

#### Scenario: Another recipe
- **WHEN** the user chose 18 g for one method and then chooses another method
- **THEN** the recipe for that method has its own amounts
