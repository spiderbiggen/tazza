# Spec Delta

## MODIFIED Requirements

### Requirement: Moving between screens
On Android a screen that opens on top of another SHALL slide in from the right, and slide out to the right when it closes. During the back gesture it SHALL move along with the finger. A move that starts before the last one has ended SHALL still go in its own direction. Screens MUST NOT fade or shrink.

#### Scenario: Open and close a bean
- **WHEN** the user opens a bean from the catalog and goes back
- **THEN** the bean slides in from the right, and out to the right again

#### Scenario: Back gesture that is not finished
- **WHEN** the user starts the back gesture and moves their finger back
- **THEN** the screen returns to its place and stays open

#### Scenario: Back before the screen is fully open
- **WHEN** the user opens a bean and starts the back gesture while it still slides in
- **THEN** the bean moves out to the right, above the catalog

#### Scenario: Other main screen
- **WHEN** the user chooses "Bags" on Home
- **THEN** My bags slides in from the right, Home slides out to the left, and the bar stays in its place with "Bags" marked

## ADDED Requirements

### Requirement: Moving between main screens
On Android another main screen SHALL slide in from the side where it is in the bar or rail, while the current one slides out on the other side: sideways with the bar, up and down with the rail. This SHALL also happen on going back to Home, along with the finger during the back gesture. The bar or rail SHALL stay in its place, and mark a chosen screen at once.

#### Scenario: Main screen that is earlier in the bar
- **WHEN** the user chooses "Bags" on Gear
- **THEN** My bags slides in from the left and Gear slides out to the right

#### Scenario: Main screen beside the rail
- **WHEN** the user chooses "Catalog" on Home in a window of 700 dp wide
- **THEN** the catalog slides in from below, Home slides out at the top, and the rail stays in its place

#### Scenario: Back to Home
- **WHEN** the user goes back from the catalog to Home, with the button or the gesture
- **THEN** Home slides in from the left and the bar stays in its place

#### Scenario: Main screen with a detail beside its list
- **WHEN** a bean is shown next to the catalog and the user chooses "Home" in the rail
- **THEN** the catalog and the bean slide out together and Home slides in
