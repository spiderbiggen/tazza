# Spec Delta

## MODIFIED Requirements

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
