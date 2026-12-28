# bean-browsing Specification

## Purpose

How the app lets anyone browse the shared catalog's beans: a list of all beans and a detail screen for one of them.

## Requirements

### Requirement: Bean list
The catalog SHALL list beans in the order the API returns them, without requiring a login. Each row SHALL show the bean's name, its roaster and origin, its tasting notes and its roast level, and SHALL leave out any of these the bean does not have.

#### Scenario: Complete bean
- **WHEN** the list shows a bean with a roaster, origin, tasting notes and roast level
- **THEN** its row shows the name, "roaster · origin", the notes and a roast meter

#### Scenario: Bean with only a name
- **WHEN** the list shows a bean that has nothing but a name
- **THEN** its row shows the name, with no placeholder text, stray separator or roast meter

#### Scenario: Logged out
- **WHEN** a logged-out user opens the catalog
- **THEN** the beans load and are shown

### Requirement: Origin of a blend
The app SHALL show "Blend" as the origin of a bean marked as a blend, in the list and on the detail screen, whether or not the bean also has an origin country.

#### Scenario: Blend with a country
- **WHEN** a bean is marked as a blend and has an origin country
- **THEN** its origin is shown as "Blend"

### Requirement: Bean detail
Tapping a bean SHALL open a screen that shows, read-only, its name, roaster, origin, process, variety, roast level, tasting notes and flavour tags by display name. Facts the bean does not have SHALL be left out. The screen SHALL also offer to log a brew of the bean and to add a bag of it, and to edit it when the user may change it.

#### Scenario: Open a bean
- **WHEN** the user taps a bean in the list
- **THEN** the detail screen for that bean opens and shows its facts

#### Scenario: Unknown roast level
- **WHEN** a bean's roast level is missing or not a known level
- **THEN** the detail screen shows a neutral thumbnail and no roast meter

#### Scenario: Logged out
- **WHEN** a logged-out user opens a bean
- **THEN** its facts are shown, and logging a brew and adding a bag are offered

#### Scenario: Added by the user
- **WHEN** a user opens a bean that they added
- **THEN** the screen offers to edit it

#### Scenario: Corrected bean
- **WHEN** the user corrects the process of the bean and saves
- **THEN** the detail screen shows the new process

### Requirement: Moving between list and detail
While the app keeps running, going back from the detail screen SHALL return to the list as the user left it, without a new loading state. On Android, the open screen SHALL survive rotation and the system ending the app's process in the background.

#### Scenario: Back to the list
- **WHEN** the user scrolls the list, opens a bean and goes back
- **THEN** the list is shown at the same scroll position

#### Scenario: Process ended in the background
- **WHEN** Android ends the process while a bean's detail is open and the user returns to the app
- **THEN** the same bean's detail is shown and going back leads to the list, which may load again

### Requirement: Loading and empty states
The app SHALL show a loading indicator while beans are first loaded, and SHALL tell the user when the catalog has no beans, also when it has other things and "Beans" is chosen. On Android, beans that are on the device SHALL be shown without a loading indicator.

#### Scenario: Empty catalog
- **WHEN** the API returns no beans
- **THEN** the catalog says there are no beans yet, and shows no error

#### Scenario: Bean on the device
- **WHEN** the user opens a bean that is on the device
- **THEN** it is shown at once

### Requirement: Failed loads
When beans or a bean cannot be loaded and are not on the device, the screen SHALL show a readable message and a retry button, and SHALL NOT show technical error details. A bean that no longer exists SHALL be reported as such, with a way back instead of a retry, also when the device still had it.

#### Scenario: Server unreachable
- **WHEN** the server cannot be reached while the list loads, and the device has no beans
- **THEN** the screen says the server cannot be reached and offers a retry

#### Scenario: Retry succeeds
- **WHEN** the user taps retry and the server responds
- **THEN** the loading indicator is shown, followed by the beans

#### Scenario: Bean no longer exists
- **WHEN** the detail screen opens for a bean the API answers with 404
- **THEN** the screen says the bean no longer exists and offers to go back

#### Scenario: Stored bean no longer exists
- **WHEN** a stored bean is shown and the API then answers with 404
- **THEN** the screen says the bean no longer exists, and the bean is gone from the list

### Requirement: Names that cannot be loaded
A failure to load roasters or flavour tags SHALL NOT stop beans from being shown. The missing roaster name or flavour tags SHALL be left out, and identifiers SHALL NOT be shown in their place.

#### Scenario: Roasters fail to load
- **WHEN** the beans load but the roasters do not
- **THEN** the list shows the beans without roaster names

#### Scenario: Flavour tags fail to load
- **WHEN** a bean loads but the flavour tag names do not
- **THEN** the detail screen shows the bean without flavour tags

### Requirement: Adding from the list
The catalog screen SHALL offer to add something, also when the catalog is empty. Once a bean, roaster or model is added, changed or deleted, the list SHALL show that without a restart and without a loading state in place of the beans already shown. When that update fails, the list SHALL keep its beans and update again the next time it is shown.

#### Scenario: Empty catalog
- **WHEN** the catalog has no beans
- **THEN** the catalog screen offers to add something

#### Scenario: New bean in the list
- **WHEN** the user adds a bean and goes back to the list
- **THEN** the list includes the new bean, with the name of its roaster

#### Scenario: Update fails
- **WHEN** a bean was added but the list cannot be loaded again
- **THEN** the beans from before stay shown, and the list is loaded again the next time it is shown

### Requirement: Photos of beans and roasters
The app SHALL show the photo of a bean instead of the bean glyph wherever it shows a thumbnail of it, and the logo of a roaster in the catalog. The glyph SHALL show while there is no photo or it cannot be loaded. On Android, photos that were shown before SHALL also show without a connection.

#### Scenario: Bean with a photo
- **WHEN** a bean with a photo is shown in the catalog, the bags, Home or its own screen
- **THEN** its photo is shown

#### Scenario: Photo cannot be loaded
- **WHEN** the photo of a bean cannot be loaded
- **THEN** the bean glyph is shown in its place
