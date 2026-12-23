# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

### Requirement: New brewer form
The app SHALL let a logged-in user add a brewer they own by choosing a brewer model, and optionally a nickname and notes, in the same way as a grinder.

#### Scenario: Add a brewer
- **WHEN** the user chooses a model and saves
- **THEN** the brewer is stored as theirs and shown on the Gear screen

#### Scenario: No brewer model chosen
- **WHEN** no model is chosen
- **THEN** the form cannot be saved
