# Spec Delta

## MODIFIED Requirements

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
