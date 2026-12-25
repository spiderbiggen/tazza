## ADDED Requirements

### Requirement: Look of actions
A button of words only SHALL be used only in dialogs and beside messages, such as an error. Elsewhere an action SHALL be an icon, a filled, tonal or outlined button, a stepper, or a row with an icon in the list it belongs to. An action with only an icon MUST have a text for screen readers.

#### Scenario: Pencil
- **WHEN** a screen reader reads the pencil of a recipe on Home
- **THEN** it says that it edits the recipe

#### Scenario: Question
- **WHEN** the app asks to confirm a deletion
- **THEN** the answers are buttons of words

## MODIFIED Requirements

### Requirement: Shared components
The design module SHALL provide the components used across screens (filter chip, static tag, status pill, roast meter, card, nudge card, text and password field, stat value, rating stars to read or to tap, bean thumbnail, stepper, tonal button, rows to add, open or show more, back button) and screens SHALL use them instead of restyling Material parts locally.

#### Scenario: Selected chip
- **WHEN** a filter chip is selected
- **THEN** it is filled with the accent colour and shows a check mark

#### Scenario: Static tag
- **WHEN** a screen shows a fact such as a tasting note as a static tag
- **THEN** the tag cannot be selected or tapped and is not announced as a button
