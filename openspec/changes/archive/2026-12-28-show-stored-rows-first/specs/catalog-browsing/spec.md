# Spec Delta

## MODIFIED Requirements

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
