# account Specification

## Purpose

The screen about the login of the user: who it is, taking their data along and logging out. What an export has in it is part of `ops`, and how the token is revoked part of `app-api-client`.

## Requirements

### Requirement: Account screen
Home SHALL lead a logged-in user to a screen that shows their username, and offers the exports and a logout.

#### Scenario: Open the account
- **WHEN** a logged-in user chooses the account on Home
- **THEN** the screen shows their username

#### Scenario: Logged out
- **WHEN** no user is logged in
- **THEN** Home does not offer the account

### Requirement: Saving an export
The app SHALL save everything, the brew log or the photos to a file that the user names, without asking for a permission. Edits that wait to be sent SHALL be sent first. When an export fails, the app SHALL say so and MUST NOT leave an incomplete file behind.

#### Scenario: Brew log
- **WHEN** the user exports the brew log and chooses a place
- **THEN** the file is there as CSV, and the screen says it is saved

#### Scenario: Connection lost halfway
- **WHEN** the connection breaks while the photos are saved
- **THEN** the screen says the server cannot be reached and the file is removed

#### Scenario: Waiting brew
- **WHEN** the user logged a brew without the server and exports once it is back
- **THEN** the export has that brew

#### Scenario: No place chosen
- **WHEN** the user leaves the choice of a place
- **THEN** nothing is exported and no error is shown

### Requirement: Logging out
The app SHALL ask before it logs out, and say how many changes were not sent yet and would be lost. After it, Home SHALL be shown as for a user who is not logged in. When the server could not be reached, the app SHALL say that the login was only removed from this device.

#### Scenario: Unsent changes
- **WHEN** two changes wait to be sent and the user chooses to log out
- **THEN** the question says that two changes are lost if the server cannot be reached

#### Scenario: Server away
- **WHEN** the user logs out while the server cannot be reached
- **THEN** the device is logged out and the screen says that the server does not know it yet
