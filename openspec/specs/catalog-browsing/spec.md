# catalog-browsing Specification

## Purpose

How the app lets anyone search and narrow the shared catalog of beans, roasters, grinders and brewers, and take something from it.

## Requirements

### Requirement: Catalog screen
The app SHALL show the beans, roasters, grinder models and brewer models of the catalog on one screen, without requiring a login. The user SHALL be able to show everything or one of the four kinds. Under "All" each kind SHALL have a heading; a kind without rows SHALL have none.

#### Scenario: Everything
- **WHEN** the user opens the catalog
- **THEN** beans, roasters, grinders and brewers are shown, each under a heading

#### Scenario: One kind
- **WHEN** the user chooses "Grinders"
- **THEN** only grinder models are shown, with their brand, model and settings

#### Scenario: Logged out
- **WHEN** a logged-out user opens the catalog
- **THEN** it loads and is shown

### Requirement: Search
The catalog SHALL be narrowed while the user types to the rows that contain every word of the search, regardless of case. A bean SHALL be found by its name, roaster, origin, process, variety, tasting notes and barcode, a roaster by its name and country, and a grinder or brewer by its brand, model and other names.

#### Scenario: Words from different fields
- **WHEN** the user searches for the name of a roaster and a tasting note
- **THEN** the beans of that roaster with that note are shown

#### Scenario: Other name of a grinder
- **WHEN** the user searches for the name a grinder is sold under elsewhere
- **THEN** the grinder is shown

#### Scenario: Nothing found
- **WHEN** nothing contains the search
- **THEN** the screen says so and offers to add something to the catalog

### Requirement: Bean filters
With "Beans" chosen, the user SHALL be able to filter by roast (light, medium or dark), origin, process and flavour tags. The filters SHALL offer the values in the catalog. A bean SHALL match every filter that is set, and any one of the chosen flavour tags. The filters SHALL be cleared in one action and SHALL NOT narrow the other kinds.

#### Scenario: Two filters
- **WHEN** the user filters on "Light" and on "Ethiopia"
- **THEN** only light and medium-light beans from Ethiopia are shown

#### Scenario: Several flavours
- **WHEN** the user chooses "Fruity" and "Floral"
- **THEN** beans with either tag are shown

#### Scenario: Blends
- **WHEN** the user filters on the origin "Blend"
- **THEN** only blends are shown, whether or not they have a country

#### Scenario: Clear
- **WHEN** the user clears the filters
- **THEN** all beans that match the search are shown

### Requirement: Beans in the user's bags
For a logged-in user, a bean with an open bag SHALL be marked as such, and the user SHALL be able to show only those beans. When the bags are not known, the mark and the filter SHALL be left out.

#### Scenario: Open bag
- **WHEN** the user has an open bag of a bean
- **THEN** its row says "In bags"

#### Scenario: Finished bag
- **WHEN** all bags of a bean are finished
- **THEN** its row offers to add a bag

#### Scenario: Logged out
- **WHEN** a logged-out user filters beans
- **THEN** there is no filter for the user's bags

### Requirement: Take something from the catalog
The row of a bean SHALL offer to add a bag of it, and the row of a grinder or brewer to add it to the user's own gear. The form SHALL open with that bean or model chosen, after a login when the user is logged out. Tapping a roaster SHALL show its beans.

#### Scenario: Add a grinder
- **WHEN** a logged-in user adds a grinder from its row
- **THEN** the form for an own grinder opens with that model chosen

#### Scenario: Logged out
- **WHEN** a logged-out user adds a bag from a row
- **THEN** the login is shown, followed by the form for a bag of that bean

#### Scenario: Beans of a roaster
- **WHEN** the user taps a roaster
- **THEN** the beans are shown with the roaster's name as the search

### Requirement: Catalog loading and failures
The catalog SHALL show a loading indicator during its first load, which on Android is only until the device has the whole catalog. When the beans cannot be loaded and the device has none, it SHALL show a readable message without technical details, and a retry. When another part cannot be loaded and the device does not have it, it SHALL show the rest and say that a part is missing, with a retry.

#### Scenario: Server unreachable
- **WHEN** the server cannot be reached and the device has no beans
- **THEN** the screen says so and offers a retry

#### Scenario: Retry succeeds
- **WHEN** the user taps retry and the server responds
- **THEN** the loading indicator is shown, followed by the catalog

#### Scenario: Roasters fail to load
- **WHEN** everything but the roasters loads, and the device has no roasters
- **THEN** beans are shown without roaster names, with a line that a part of the catalog is missing

#### Scenario: Catalog on the device
- **WHEN** the Android app loaded the whole catalog before and the user opens it again after a restart
- **THEN** it is shown at once, and new beans appear when the server has answered

#### Scenario: Only the user's own beans on the device
- **WHEN** the device has the beans of the user's bags, but never loaded the whole catalog
- **THEN** the loading indicator is shown until the server answers, and those beans are shown if it cannot be reached

### Requirement: Catalog kept in place
Going back to the catalog SHALL show it as the user left it, with its search, filters and scroll position, and without a loading state. On Android the search and filters SHALL survive the system ending the app's process.

#### Scenario: Back from a bean
- **WHEN** the user searches, opens a bean and goes back
- **THEN** the same results are shown at the same scroll position

#### Scenario: Process ended
- **WHEN** Android ends the process while the catalog is filtered and the user returns
- **THEN** the same search and filters are applied

### Requirement: Scan a bag
On Android the search of the catalog SHALL offer to scan the barcode of a bag. When one bean has that barcode, the form to add a bag of it SHALL open. When several have it, the search SHALL show them. When none has it, the form for a new bean SHALL open with the barcode filled in. Leading zeros SHALL NOT count. The forms come after a login when the user is logged out.

#### Scenario: Known barcode
- **WHEN** the user scans a bag and one bean has its barcode
- **THEN** the form for a bag of that bean opens

#### Scenario: Several beans
- **WHEN** two beans have the scanned barcode
- **THEN** the catalog shows those two, each with the offer to add a bag

#### Scenario: Unknown barcode
- **WHEN** no bean has the scanned barcode
- **THEN** the form for a new bean opens with that barcode, and says that it is not in the catalog yet

#### Scenario: Scanner closed
- **WHEN** the user closes the scanner without scanning
- **THEN** the catalog is as it was

#### Scenario: Scanner cannot start
- **WHEN** the phone cannot start the scanner
- **THEN** the app says so and that the barcode can be typed instead
