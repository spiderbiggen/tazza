# Spec Delta

## ADDED Requirements

### Requirement: Stored data first
The Android app SHALL show the data that is on the device without waiting for the server. It SHALL show a loading indicator only while the device does not have what the screen needs and the server has not answered yet. Reading the device SHALL NOT make a loading indicator flash: it only appears when the wait is long enough to notice.

#### Scenario: Slow server
- **WHEN** the device has synced before, and the user starts the app while the server takes 10 seconds to answer
- **THEN** Home shows the stored bags, recipe and brews at once, without a loading indicator

#### Scenario: First login
- **WHEN** the user logs in on a device that has not synced before
- **THEN** a loading indicator is shown until the first sync is done

#### Scenario: Synced without any bags
- **WHEN** the device has synced before and the user has no bags
- **THEN** the bags screen says at once that there are none

#### Scenario: Another user
- **WHEN** another user logs in while the device has rows of the first
- **THEN** nothing of the first user is shown while the app waits for the server

### Requirement: Refresh behind the screen
Each time a screen with such data is shown, the Android app SHALL ask the server for what changed, and SHALL show changes in place. What the user chose, searched for or scrolled to SHALL stay as it is.

#### Scenario: Change on another device
- **WHEN** a bag was finished on another device and the user opens the bags screen
- **THEN** the bag is first shown as open, and moves to the finished ones once the server has answered

#### Scenario: Nothing changed
- **WHEN** the server has nothing newer
- **THEN** the screen stays as it is

#### Scenario: Choice on Home
- **WHEN** the user chooses another bag on Home before the server has answered
- **THEN** that bag stays chosen when the newer data is shown

#### Scenario: Edit during a refresh
- **WHEN** the user adds a bean while the list of beans is on its way from the server
- **THEN** the new bean is shown and does not disappear when that list arrives

### Requirement: Failed refresh
When the server cannot give newer data, the Android app SHALL keep showing the data on the device. When the server rejects the login, screens with the user's own rows SHALL say that the login expired, and the rows and waiting edits SHALL stay on the device.

#### Scenario: Server unreachable
- **WHEN** the server cannot be reached and the device has synced before
- **THEN** the stored data is shown and stays, without an error in its place

#### Scenario: Rejected login
- **WHEN** the server rejects the login while stored bags are shown
- **THEN** the bags screen says that the login expired, and shows the bags again after the same user logged in

### Requirement: Forms on stored data
On Android, a form SHALL start from the data on the device. While the user has not changed anything in it, it SHALL take over newer values. After a change it MUST NOT replace what the user entered, and choices such as bags and grinders SHALL still be updated.

#### Scenario: Newer values in an untouched form
- **WHEN** the user opens the form of a bag that was corrected on another device, and touches nothing
- **THEN** the form shows the corrected values once the server has answered

#### Scenario: Newer values in a changed form
- **WHEN** the user has typed a weight before the server answers
- **THEN** every field keeps the value it had

#### Scenario: New grinder among the choices
- **WHEN** a grinder was added on another device and the log form is open with a dose filled in
- **THEN** the grinder can be chosen once the server has answered, and the dose stays
