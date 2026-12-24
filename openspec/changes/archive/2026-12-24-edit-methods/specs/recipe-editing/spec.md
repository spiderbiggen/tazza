# Spec Delta

## ADDED Requirements

### Requirement: Own methods in the app
The screen with recipes SHALL list the user's own brew methods with their type, and SHALL offer to add one with a name and a type. The user SHALL be able to change both later. A method that was added SHALL be offered wherever a method is chosen.

#### Scenario: Add a moka pot
- **WHEN** the user adds a method "Moka pot" of the type "Other"
- **THEN** Home, the log form and the recipe form offer it

#### Scenario: Without a name or type
- **WHEN** the name is empty or no type is chosen
- **THEN** the method cannot be saved

### Requirement: Deleting an own method
The user SHALL be able to delete an own method after a question that says its recipes and brews stay.

#### Scenario: Deleted
- **WHEN** the user deletes a method and confirms it
- **THEN** it is no longer offered, and the brews made with it are still in the history

#### Scenario: Gone in the meantime
- **WHEN** the user opens a method that was deleted on another device
- **THEN** the app says that it no longer exists and offers to go back
