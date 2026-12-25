# recipe-editing Specification

## Purpose

How the user sees, adds and changes brew recipes in the app. What a recipe holds and who can see it is part of `recipes`.

## Requirements

### Requirement: Recipe list
The app SHALL have a screen with the user's own recipes and the built-in ones under a heading each. Each recipe SHALL show its method and amounts, and the bean or brewer it is for. The screen SHALL offer to add a recipe beside the heading of the own ones.

#### Scenario: Recipe for a brewer
- **WHEN** the list has the recipe for the Bambino Plus
- **THEN** it says that the recipe is for that brewer

#### Scenario: No own recipes
- **WHEN** the user has no recipes
- **THEN** the screen says so, and shows the built-in ones

### Requirement: Copying a built-in recipe
A built-in recipe SHALL open as a new recipe with the same values, and saving it MUST leave the built-in one unchanged.

#### Scenario: Copy
- **WHEN** the user opens the built-in pour-over, changes the dose and saves
- **THEN** they have an own recipe with that dose and the other values of the built-in one

### Requirement: Correcting an own recipe
An own recipe SHALL open with its stored values. Values that the form does not show SHALL stay as they are. The user SHALL be able to delete it after a question.

#### Scenario: Range for a grinder the user does not have
- **WHEN** a recipe has a grind range for such a grinder and the user changes the name
- **THEN** the range is still in the recipe

#### Scenario: Deleted recipe
- **WHEN** the user deletes a recipe and confirms it
- **THEN** it is gone from the list, and brews made with it stay

#### Scenario: Gone in the meantime
- **WHEN** the user opens a recipe that was deleted on another device
- **THEN** the app says that it no longer exists and offers to go back

### Requirement: Recipe form
The form SHALL ask for a name, method, dose and target weight, and optionally a time, a temperature as a number and in words, a rest window and notes. It SHALL offer the beans of open bags and the user's brewers for the method to make the recipe for. For a brewer without a known temperature it MUST NOT ask for one. What was typed SHALL survive the system ending the app.

#### Scenario: Recipe for a bean
- **WHEN** the user makes a recipe for the bean of an open bag
- **THEN** Home recommends it for that bean only

#### Scenario: Incomplete
- **WHEN** the name or an amount is missing, or the rest window ends before it starts
- **THEN** the recipe cannot be saved

#### Scenario: Method that is gone
- **WHEN** the user opens a recipe with an own method that was deleted
- **THEN** they have to choose another method before they can save it

### Requirement: Steps in the form
The user SHALL be able to add, change and remove steps with a type, a start in seconds, and optionally a weight and a note. The app SHALL store them in order of time.

#### Scenario: Step in between
- **WHEN** the user adds a step at 60 seconds after one at 90 seconds
- **THEN** the stored recipe has the one at 60 seconds first

### Requirement: Grind ranges in the form
The form SHALL ask for the lowest and highest setting for each grinder model that the user owns. Both SHALL be on the dial and in order, or both empty.

#### Scenario: One end only
- **WHEN** only the lowest setting is typed
- **THEN** the recipe cannot be saved

### Requirement: Sharing a recipe
The form SHALL offer to share a recipe, off by default, and SHALL say that anyone can then read it. It MUST NOT offer this for a recipe with an own method.

#### Scenario: Copy of a built-in recipe
- **WHEN** the user copies a built-in recipe
- **THEN** the copy is not shared unless the user turns that on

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
