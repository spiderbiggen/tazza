# app-navigation Specification

## Purpose

The main screens of the app and how the user moves between them.

## ADDED Requirements

### Requirement: Bottom bar
The app SHALL show a bar at the bottom of its main screens, with an icon and a name for each and the current one marked. It SHALL NOT be shown on forms, detail screens and the login.

#### Scenario: Go to the bags
- **WHEN** the user chooses "Bags" on the bean list
- **THEN** My bags is shown and "Bags" is marked as current

#### Scenario: Open a detail screen
- **WHEN** the user opens a bean from the list
- **THEN** the bar is not shown

#### Scenario: Current screen chosen again
- **WHEN** the user chooses the screen that is already shown
- **THEN** nothing changes

### Requirement: Back from a main screen
Going back from another main screen SHALL lead to the screen the app starts on, as the user left it.

#### Scenario: Back from the bags
- **WHEN** the user scrolls the bean list, goes to the bags and goes back
- **THEN** the bean list is shown at the same place
