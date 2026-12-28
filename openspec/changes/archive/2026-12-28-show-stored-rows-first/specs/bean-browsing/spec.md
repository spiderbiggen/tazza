# Spec Delta

## MODIFIED Requirements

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
