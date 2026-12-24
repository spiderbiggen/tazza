# Spec Delta

## MODIFIED Requirements

### Requirement: Offline behaviour
The Android app SHALL keep working from its cache when the server is down and queue writes and photo uploads until it returns. It SHALL show the user's rows as last synced with their waiting edits, and the catalog as last loaded. Edits SHALL be sent in the order in which they were made, with the time at which they were made. Deleting a shared row SHALL need the server.

#### Scenario: Server down
- **WHEN** the server is unreachable
- **THEN** logging a brew succeeds locally and syncs later

#### Scenario: Never synced
- **WHEN** the server is unreachable and the device never synced
- **THEN** the app says that the server cannot be reached

#### Scenario: Roaster and bean
- **WHEN** the user adds a bean with a new roaster while the server is unreachable
- **THEN** the roaster is sent before the bean

#### Scenario: Photo without the server
- **WHEN** the user adds a bean with a photo while the server is unreachable
- **THEN** the app shows the photo, and uploads it before it sends the bean

### Requirement: Refused offline edits
When the server refuses an edit that waited, the app SHALL drop it and show what the server has. Edits after it SHALL still be sent. The main screens SHALL say how many edits were refused until the user closes that notice.

#### Scenario: Later edit on another device
- **WHEN** a bag was edited offline and later on another device
- **THEN** the app shows the edit of the other device after the next sync

#### Scenario: Unusable photo
- **WHEN** the server cannot use a photo that waited
- **THEN** its bean is sent without a photo, and the notice counts it

## ADDED Requirements

### Requirement: Sending in the background
The Android app SHALL send edits that wait once the device has a network, also when the app is closed, and SHALL try again later while the server is unreachable. The main screens SHALL say how many edits wait.

#### Scenario: App closed
- **WHEN** the user logs a brew without a network, closes the app and comes home
- **THEN** the brew is sent without opening the app

#### Scenario: Waiting edits
- **WHEN** two edits wait
- **THEN** the main screens say that 2 changes will be sent later
