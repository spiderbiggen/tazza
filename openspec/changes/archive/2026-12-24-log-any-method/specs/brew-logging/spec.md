# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Espresso log form`
- TO: `### Requirement: Log form`

## MODIFIED Requirements

### Requirement: Log form
The app SHALL offer to log a brew from Home, a bag and a bean. The form SHALL take a method, grinder, grind setting and dose. Optional are the brewer, time, rating of sour, balanced or bitter, score of 1 to 5, taste tags, notes, a yield for espresso, and water and its temperature for other methods. It SHALL show the ratio of dose to yield or water once both are known.

#### Scenario: Only the required fields
- **WHEN** the user saves with a method, grinder, grind setting and dose and nothing else
- **THEN** the brew is saved

#### Scenario: Missing dose
- **WHEN** the dose is empty or zero
- **THEN** the form cannot be saved

#### Scenario: Ratio
- **WHEN** the dose is 18 g and the yield is 36 g
- **THEN** the form shows a ratio of 1:2.0

#### Scenario: Pour-over
- **WHEN** the method is pour-over
- **THEN** the form asks for water and temperature and not for a yield

### Requirement: Choice of grinder
The form SHALL select the grinder of the latest brew with the bean and method, or the user's only grinder. With several grinders the user can choose another. Without any, the form SHALL say that a grinder is needed and SHALL NOT be savable. The form SHALL always offer to add a grinder.

#### Scenario: One grinder
- **WHEN** the user has one grinder
- **THEN** it is selected without asking

#### Scenario: No grinder
- **WHEN** the user has no grinder
- **THEN** the form says a grinder has to be added first, and offers to add one

### Requirement: Values from the last brew
The form SHALL start with the grind setting and dose of the user's latest brew with the same bean, grinder and method, or with another bean when there is none. A grind setting from before the grinder was last calibrated MUST NOT be used. Results such as yield, time and rating MUST start empty.

#### Scenario: Repeat brew
- **WHEN** the latest espresso with this bean and grinder used setting 14 and 18 g
- **THEN** the form opens with 14 and 18 g, and an empty yield and time

#### Scenario: Calibrated since
- **WHEN** the grinder was calibrated after the user's last espresso with it
- **THEN** the dose is filled in and the grind setting is empty

#### Scenario: New bean
- **WHEN** the bean has no espresso yet, and the latest one with this grinder used setting 12 and 17 g
- **THEN** the form opens with 12 and 17 g

#### Scenario: First brew
- **WHEN** the user has no espresso with the grinder yet
- **THEN** the grind setting and dose are empty

### Requirement: Brew history of a bean
The bean detail screen SHALL show a logged-in user's brews of that bean, newest first, with the date, method, grind setting, dose, and the yield, water, temperature, time, rating and score that were logged. A failure to load them SHALL NOT hide the bean.

#### Scenario: After saving
- **WHEN** the user saves a brew
- **THEN** the bean's detail screen is shown with the new brew at the top

#### Scenario: No brews
- **WHEN** a logged-in user has not brewed the bean
- **THEN** the screen says there are no brews yet

#### Scenario: Logged out
- **WHEN** the user is logged out
- **THEN** the bean is shown without brews and without an error

#### Scenario: Brews fail to load
- **WHEN** the bean loads but its brews do not
- **THEN** the bean is shown, with a message and a retry in place of the brews

### Requirement: Choice of bag
The log form SHALL offer the user's open bags of the bean, by roast date. It SHALL start with the bag the user came from, otherwise the bag of the latest brew with the bean when that is still open, otherwise the only open bag. The user SHALL be able to choose another or none. Without open bags the form SHALL NOT mention bags.

#### Scenario: From a bag
- **WHEN** the user opens the form from a bag's screen
- **THEN** that bag is selected and the brew is stored with it

#### Scenario: One open bag
- **WHEN** the user opens the form from the bean and has one open bag of it
- **THEN** that bag is selected

#### Scenario: New bag opened
- **WHEN** the latest espresso was from a bag that is finished, and two bags are open
- **THEN** no bag is selected and both are offered

#### Scenario: No bag
- **WHEN** the user deselects the bag and saves
- **THEN** the brew is stored without a bag

## ADDED Requirements

### Requirement: Choice of method
The form SHALL offer the built-in methods and the user's own. It SHALL start with the method of the latest brew with the bean, or else one that the user has a brewer for. Another method SHALL bring the grinder, setting and dose of its own latest brew, keep a dose the user typed, and clear the water and temperature.

#### Scenario: Another method
- **WHEN** the form starts with an espresso at 14 and the user chooses pour-over, last brewed at 40
- **THEN** the setting is 40

#### Scenario: Own method
- **WHEN** the user has added "Moka pot" as a method
- **THEN** the form offers it

### Requirement: Choice of brewer
The form SHALL offer the user's brewers for the method, and start with the one of the latest brew with that method or the only one. Choosing none SHALL be possible. It MUST NOT ask for a temperature when the chosen brewer has none that is known, or for espresso without a brewer.

#### Scenario: Bambino Plus
- **WHEN** the chosen brewer is a Bambino Plus
- **THEN** the form does not ask for a temperature

#### Scenario: No brewers
- **WHEN** the user has no brewer for the method
- **THEN** the form does not mention brewers

### Requirement: Starting from a recommendation
Opened from Home, the form SHALL start with the recommended method, grinder, setting, dose, water and temperature, and SHALL store the recipe with the brew. The yield SHALL start empty. Choosing another method SHALL let go of the recipe.

#### Scenario: Pour-over from Home
- **WHEN** Home recommends 15 g and 250 g water at 94 degrees and setting 40, and the user logs it
- **THEN** the form starts with those values, and the stored brew names the recipe
