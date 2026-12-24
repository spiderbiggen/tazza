# data-entry Specification

## Purpose

How the user adds what a brew needs from the app: beans and their roasters in the shared catalog, and the grinders they own.

## Requirements

### Requirement: New bean form
The app SHALL let a logged-in user add a bean with a name and optionally a roaster, origin country, process, variety, roast level, flavour tags, tasting notes, barcode and whether it is a blend. Only the name SHALL be required. After saving, the app SHALL show the new bean's detail screen, from which going back leads to the list.

#### Scenario: Only a name
- **WHEN** the user enters a name and nothing else, and saves
- **THEN** the bean is stored and its detail screen is shown

#### Scenario: Blank name
- **WHEN** the name is empty or only spaces
- **THEN** the form cannot be saved

#### Scenario: Several tasting notes
- **WHEN** the user enters "blackcurrant, grapefruit" as tasting notes
- **THEN** the bean is stored with two notes

#### Scenario: Back after saving
- **WHEN** the user goes back from the detail screen of the bean they just added
- **THEN** the bean list is shown, not the form

#### Scenario: Barcode
- **WHEN** the user enters the digits of the barcode on the bag
- **THEN** the bean is stored with that barcode

### Requirement: Roaster of a new bean
The bean form SHALL suggest existing roasters that match what the user types, ignoring case. It SHALL offer to add the typed name as a new roaster only when no roaster has that name. A new roaster MUST be created only when the user chose to add it, and only when the bean is saved.

#### Scenario: Existing roaster
- **WHEN** the catalog has "Kiln & Co" and the user types "kiln"
- **THEN** "Kiln & Co" is suggested and can be chosen

#### Scenario: Same name in another case
- **WHEN** the catalog has "Kiln & Co" and the user types "kiln & co"
- **THEN** the existing roaster is suggested and adding a new one is not offered

#### Scenario: New roaster
- **WHEN** the user chooses to add "Nordlys" as a new roaster and saves the bean
- **THEN** the roaster is stored and the bean refers to it

#### Scenario: Typed but not chosen
- **WHEN** the roaster field has text for which nothing was chosen
- **THEN** the form asks to choose a roaster or clear the field, and cannot be saved

#### Scenario: Form abandoned
- **WHEN** the user chooses to add a new roaster and leaves the form without saving
- **THEN** no roaster is stored

### Requirement: Choices that cannot be loaded
A failure to load the roasters or flavour tags SHALL NOT stop the user from adding a bean without them. The form SHALL show a message and a retry in place of the choice that failed, and SHALL keep what was entered.

#### Scenario: Roasters fail to load
- **WHEN** the roasters cannot be loaded
- **THEN** a roaster cannot be chosen or added, a retry is offered, and the bean can be saved without one

#### Scenario: Retry succeeds
- **WHEN** the user retries and the roasters load
- **THEN** the roaster can be chosen and the other fields are unchanged

### Requirement: New grinder form
The app SHALL let a logged-in user add a grinder they own by choosing a grinder model, and optionally a nickname and notes. Models SHALL be shown with their brand, name and other names. When the models cannot be loaded, the form SHALL say so and offer a retry.

#### Scenario: Add a grinder
- **WHEN** the user chooses a model and saves
- **THEN** the grinder is stored as theirs, without a calibration time

#### Scenario: No model chosen
- **WHEN** no model is chosen
- **THEN** the form cannot be saved

#### Scenario: Known under another brand
- **WHEN** the form shows the Sage the Smart Grinder Pro
- **THEN** its Breville name is shown with it

### Requirement: Keeping unsaved entries
The bean, grinder and brewer forms SHALL keep the entered values when saving fails, and on Android also through rotation and the system ending the app in the background. Trying again MUST NOT store a bean, roaster, grinder or brewer twice. While saving, a form SHALL show progress and MUST NOT be submitted again.

#### Scenario: Server unreachable
- **WHEN** saving fails because the server cannot be reached
- **THEN** the form says so, keeps every value and lets the user try again

#### Scenario: Roaster stored but bean not
- **WHEN** a new roaster is stored, saving the bean fails, and the user tries again
- **THEN** one roaster and one bean are stored

#### Scenario: Response lost
- **WHEN** the server stored a grinder but the app did not receive the response, and the user tries again
- **THEN** one grinder is stored, with the values of the last attempt

#### Scenario: Token revoked
- **WHEN** saving fails because the token was revoked and the user logs in again
- **THEN** the form is shown with the values entered before

### Requirement: New brewer form
The app SHALL let a logged-in user add a brewer they own by choosing a brewer model, and optionally a nickname and notes, in the same way as a grinder.

#### Scenario: Add a brewer
- **WHEN** the user chooses a model and saves
- **THEN** the brewer is stored as theirs and shown on the Gear screen

#### Scenario: No brewer model chosen
- **WHEN** no model is chosen
- **THEN** the form cannot be saved

### Requirement: Model that is not listed
The forms for an own grinder or brewer SHALL lead to the form for a model that is not listed. After it is stored, the own form SHALL offer the new model and SHALL have kept what was entered.

#### Scenario: New model
- **WHEN** the user types a nickname, adds a grinder model that is not listed and saves it
- **THEN** the form for the own grinder is shown with the nickname, and the new model can be chosen

### Requirement: Scanned barcode of a bean
On Android the barcode field of the bean form SHALL offer to scan the barcode. After saving a new bean whose form was opened by scanning a bag, the app SHALL open the form for a bag of that bean, from which going back leads to the bean.

#### Scenario: Scan into the field
- **WHEN** the user scans a barcode from the field
- **THEN** the field has its digits, and the rest of the form is as it was

#### Scenario: New bean from a bag
- **WHEN** the user scans a bag that is not in the catalog, enters the name of the bean and saves
- **THEN** the bean is stored with the barcode, and the form for a bag of it opens

### Requirement: Origin of a bean
While the user types the origin of a bean, the form SHALL suggest countries whose name, or the name of one of their regions, matches, ignoring case and accents. Choosing a suggestion SHALL fill in the country. Any other origin SHALL be accepted too, and a failure to load the suggestions SHALL NOT be shown.

#### Scenario: Region on the bag
- **WHEN** the user types "yirga" and chooses "Yirgacheffe, Ethiopia"
- **THEN** the origin is "Ethiopia"

#### Scenario: Origin that is not known
- **WHEN** the user types an origin without suggestions and saves
- **THEN** the bean is stored with that origin
