# Spec Delta

## ADDED Requirements

### Requirement: Recipes for a bag
The screen of an open bag SHALL list the recommended recipe for each method that the user has a brewer for or has brewed with, or for all methods when there are none of these. Each SHALL show the dose, the target, and the temperature and grind setting when they are known. Choosing one SHALL start its timer with that bag. Without recipes nothing SHALL be shown, and a failure to load them SHALL NOT hide the bag.

#### Scenario: Start from the bag
- **WHEN** the user chooses the pour-over recipe on the screen of a bag
- **THEN** the timer for that recipe is shown, and logging the brew leads back to the bag

#### Scenario: Only what can be brewed
- **WHEN** the user has a V60 and no espresso machine, and never brewed an espresso
- **THEN** the pour-over recipe is listed and the espresso is not

#### Scenario: Finished bag
- **WHEN** the bag is finished
- **THEN** no recipes are shown
