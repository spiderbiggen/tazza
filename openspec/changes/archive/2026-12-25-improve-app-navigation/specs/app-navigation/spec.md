## ADDED Requirements

### Requirement: Moving between screens
On Android a screen that opens on top of another SHALL slide in from the right, and slide out to the right when it closes. During the back gesture it SHALL move along with the finger. Screens MUST NOT fade or shrink. Choosing another main screen in the bar or rail SHALL show it at once.

#### Scenario: Open and close a bean
- **WHEN** the user opens a bean from the catalog and goes back
- **THEN** the bean slides in from the right, and out to the right again

#### Scenario: Back gesture that is not finished
- **WHEN** the user starts the back gesture and moves their finger back
- **THEN** the screen returns to its place and stays open

#### Scenario: Other main screen
- **WHEN** the user chooses "Bags" on Home
- **THEN** My bags is shown without an animation
