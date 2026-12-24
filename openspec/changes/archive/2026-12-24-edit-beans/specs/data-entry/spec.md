# Spec Delta

## MODIFIED Requirements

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
