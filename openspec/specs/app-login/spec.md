# app-login Specification

## Purpose

When the app asks the user to log in, and how the login screen behaves. How the token is stored and sent is part of `app-api-client`.

## Requirements

### Requirement: Login when needed
The app SHALL ask for a login only when the user starts something that needs one, and SHALL continue with it after a successful login. Browsing beans MUST NOT need a login.

#### Scenario: Log a brew while logged out
- **WHEN** a logged-out user chooses to log a brew and then logs in
- **THEN** the log form for that bean opens

#### Scenario: Add a bean while logged out
- **WHEN** a logged-out user chooses to add a bean and then logs in
- **THEN** the form for a new bean opens

#### Scenario: Login abandoned
- **WHEN** the user goes back from the login screen
- **THEN** the screen they came from is shown and nothing else has changed

#### Scenario: Add a bag while logged out
- **WHEN** a logged-out user chooses to add a bag of a bean and then logs in
- **THEN** the form for a new bag of that bean opens

#### Scenario: Bags while logged out
- **WHEN** a logged-out user goes to My bags
- **THEN** the screen says a login is needed and offers one, after which the bags are shown

#### Scenario: Gear while logged out
- **WHEN** a logged-out user goes to the Gear screen
- **THEN** the screen says a login is needed and offers one, after which the gear is shown

#### Scenario: Home while logged out
- **WHEN** a logged-out user opens the app
- **THEN** Home says a login is needed and offers one, and the beans can be reached without it

### Requirement: Login screen
The login screen SHALL ask for a username and password, hide the password as it is typed, except that the last character may show briefly when the device is set to do so, and log in with a name that identifies the device. It SHALL NOT send a login with an empty username or password, or a second one while the first is running. Password managers SHALL be able to fill in both fields.

#### Scenario: Empty password
- **WHEN** the password is empty
- **THEN** the user cannot submit the login

#### Scenario: Password manager
- **WHEN** a password manager fills in the login
- **THEN** both the username and the password are filled in

#### Scenario: Slow server
- **WHEN** a login is running
- **THEN** the screen shows progress and cannot be submitted again

### Requirement: Failed login
When a login fails, the screen SHALL say why in readable terms and keep the username. Wrong credentials SHALL be told apart from a server that cannot be reached, and from too many attempts.

#### Scenario: Wrong password
- **WHEN** the server rejects the credentials
- **THEN** the screen says the username or password is wrong, without saying which

#### Scenario: Server unreachable
- **WHEN** the server cannot be reached
- **THEN** the screen says so and the user can try again

#### Scenario: Too many attempts
- **WHEN** the server refuses a login because there were too many
- **THEN** the screen says to wait a minute, and keeps the username and the password

### Requirement: Rejected token
When the server no longer accepts the stored token, the app SHALL offer to log in again and SHALL keep what the user had entered.

#### Scenario: Token revoked while filling in a form
- **WHEN** saving a brew fails because the token was revoked and the user logs in again
- **THEN** the form is shown with the values entered before
