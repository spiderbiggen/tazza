# brew-logging Specification

## Purpose

How the user logs a brew in the app, and sees the brews made with that bean before.

## Requirements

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

### Requirement: Grind setting input
The form SHALL show one value for `single` and `clicks` grinders and two for `coarse_fine`, and SHALL accept only values inside the grinder's range. The value can be typed or changed one grinder step at a time.

#### Scenario: Step up
- **WHEN** the setting is 14 on a grinder with a step of 1 and the user taps plus
- **THEN** the setting is 15

#### Scenario: End of the range
- **WHEN** the setting is at the grinder's maximum
- **THEN** it cannot be increased further

#### Scenario: Two dials
- **WHEN** the chosen grinder is of type `coarse_fine`
- **THEN** the form asks for both the coarse and the fine setting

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

### Requirement: Keeping an unsaved brew
The form SHALL keep the entered values when saving fails, and on Android also through rotation and the system ending the app in the background. Trying again MUST NOT store the brew twice.

#### Scenario: Server unreachable
- **WHEN** saving fails because the server cannot be reached
- **THEN** the form says so, keeps every value and lets the user try again

#### Scenario: Response lost
- **WHEN** the server stored the brew but the app did not receive the response, and the user tries again
- **THEN** one brew is stored, with the values of the last attempt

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

### Requirement: Grinder added from the log form
After the user adds a grinder from the log form, the form SHALL be shown again with that grinder selected and an empty grind setting. Every other value the user entered SHALL be kept.

#### Scenario: First grinder
- **WHEN** a user without a grinder adds one from the log form
- **THEN** the log form shows it as selected and asks for its grind setting

#### Scenario: Another grinder
- **WHEN** the user has typed a dose of 18 g and notes, and adds a second grinder
- **THEN** the second grinder is selected, the grind setting is empty, and the dose and notes are unchanged

#### Scenario: Adding abandoned
- **WHEN** the user goes back from the grinder form without saving
- **THEN** the log form is unchanged

#### Scenario: Grinders fail to load afterwards
- **WHEN** the grinder is stored but the log form cannot load it
- **THEN** the form keeps its values, says so and offers a retry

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

### Requirement: Correcting a brew
The screen of a brew SHALL offer to correct it, in the log form with its values, without a suggested setting. Saving SHALL replace the brew and keep when it was made. Its bag SHALL be offered also when that is finished. A grinder, bag, brewer or method of the brew that the user no longer has SHALL be offered as a deleted one, and stay with the brew unless the user chooses another. The setting on a deleted grinder MUST stay as it was.

#### Scenario: Wrong rating
- **WHEN** the user corrects a brew that was rated sour, chooses balanced and saves
- **THEN** the same brew is balanced, with its date and other values unchanged

#### Scenario: Finished bag
- **WHEN** the user corrects the time of a brew from a bag that is finished
- **THEN** the brew stays with that bag

#### Scenario: Deleted gear
- **WHEN** the user corrects the notes of a brew whose grinder, bag, brewer and method were deleted
- **THEN** the form shows each as deleted, and only the notes of the brew change

#### Scenario: Deleted in the meantime
- **WHEN** the user opens a brew that was deleted on another device
- **THEN** the app says it no longer exists and offers to go back

### Requirement: Deleting a brew
The user SHALL be able to delete a logged brew after confirming it.

#### Scenario: Confirmed
- **WHEN** the user chooses to delete a brew and confirms
- **THEN** the history is shown without it, and its dose is back in what is left of the bag

#### Scenario: Cancelled
- **WHEN** the user chooses to delete a brew and cancels
- **THEN** nothing is deleted

### Requirement: Reading a brew
A brew on Home or in the history of a bean or bag SHALL open a screen that shows, read-only, its bean, when it was made, the score, the dose, the yield or water, the ratio, the time, the method, brewer, grinder, setting, temperature and bag, and the taste, tags and notes. What was not logged SHALL be left out, and what the user no longer has SHALL be shown as deleted.

#### Scenario: Look up a setting
- **WHEN** the user opens a brew
- **THEN** its values are shown without fields to type in

#### Scenario: Corrected
- **WHEN** the user corrects the brew from this screen and saves
- **THEN** the screen shows the new values

#### Scenario: Deleted
- **WHEN** the user deletes the brew from the form
- **THEN** the screen that the brew was opened from is shown
