# home Specification

## Purpose

The screen the app starts on: what to brew now and how. What it recommends is described in `recommendation`.

## Requirements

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

### Requirement: Recommended recipe
Home SHALL show the recommended recipe for the choice: dose, yield for espresso or water for other methods, and temperature and time when they are known. It SHALL show the status of the bag for the rest window of that recipe. Without a recipe it SHALL say so and still show the grind setting.

#### Scenario: Unknown temperature
- **WHEN** the recipe is the one for the Bambino Plus
- **THEN** no temperature is shown

#### Scenario: Own method without a recipe
- **WHEN** the user chooses an own method that has no recipe
- **THEN** Home says there is no recipe for it yet

### Requirement: Grind setting to start with
Home SHALL show the setting for the user's grinder and where it comes from: the last brew and which way it was changed, the usual setting, or the recipe. A user with several grinders SHALL be able to choose another. Without a setting it SHALL say so, and without a grinder it SHALL offer to add one.

#### Scenario: Sour last time
- **WHEN** the last brew with this bean, method and grinder was sour at 14 on a grinder where lower is finer
- **THEN** 13 is shown, with the text that it is finer than the last brew

#### Scenario: Never brewed
- **WHEN** the bean was never brewed and the recipe has a range for the grinder
- **THEN** the middle of the range is shown as a starting point

#### Scenario: No grinder
- **WHEN** the user has no grinder
- **THEN** Home offers to add one

### Requirement: Latest brews
Home SHALL show the three latest brews with the bean, the day, the method and the score, and open the one that is chosen.

#### Scenario: Open a brew
- **WHEN** the user chooses a brew
- **THEN** that brew is shown

#### Scenario: Back from a brew
- **WHEN** the user goes back from it
- **THEN** Home is shown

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

### Requirement: Choice of brewer
With several brewers for the chosen method, Home SHALL let the user choose one. It SHALL start with the one of the latest brew with the method, or else with the first. The recipe and its temperature SHALL be for that brewer, and the log form SHALL start with it. With one or none, Home SHALL NOT mention brewers.

#### Scenario: Two espresso machines
- **WHEN** the user has a Bambino Plus and a Gaggia Classic, and chooses the Bambino Plus
- **THEN** the recipe for the Bambino Plus is shown, without a temperature

#### Scenario: Log with the chosen brewer
- **WHEN** the user logs a brew after choosing the Gaggia Classic
- **THEN** the log form has the Gaggia Classic selected

### Requirement: Changing the recommended recipe
Home SHALL open the recommended recipe in the recipe form: a built-in one as a copy, and an own one to correct it. Without a recipe it SHALL offer to add one for the chosen method. It SHALL also lead to all recipes.

#### Scenario: Adapted recipe
- **WHEN** the user adapts the recommended built-in recipe and saves it with 20 g of coffee
- **THEN** Home recommends the copy with 20 g

#### Scenario: No recipe
- **WHEN** there is no recipe for the chosen method and the user adds one
- **THEN** the form starts with that method

### Requirement: Amount of coffee
Home SHALL let the user make the recommended recipe with less or more coffee, in steps of 1 g, with a stepper around the amount. The water or yield and the weights of the steps SHALL be multiplied by the same factor, rounded to 0.1 g, and the timer and the log form SHALL use them. The stored recipe, its times and its temperature MUST NOT change. The amount SHALL count until the recipe is changed, and SHALL survive the system ending the app.

#### Scenario: Bigger cup
- **WHEN** the recipe has 15 g of coffee and 250 g of water, and the user asks for 18 g of coffee
- **THEN** Home shows 300 g of water, and a pour up to 150 g becomes one up to 180 g in the timer

#### Scenario: Another recipe
- **WHEN** the user chose 18 g for one method and then chooses another method
- **THEN** the recipe for that method has its own amounts

### Requirement: Words of a recipe
Home SHALL show the temperature in words and the notes of the recommended recipe below its amounts, as far as the recipe has them.

#### Scenario: Temperature in words
- **WHEN** the recipe has no temperature as a number, and "Just off the boil" in words
- **THEN** Home shows "Just off the boil"

#### Scenario: Neither
- **WHEN** the recipe has no temperature in words and no notes
- **THEN** Home shows only the amounts
