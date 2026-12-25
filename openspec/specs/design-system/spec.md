# Design System Specification

## Purpose
The shared theme and reusable components every screen of the app is built from.

## Requirements

### Requirement: Shared theme
The app SHALL provide one `TazzaTheme` in a shared module that supplies light and dark Material 3 colour schemes, shapes, typography and spacing, and every screen SHALL be built inside it.

#### Scenario: Theme follows the system
- **WHEN** the device is in dark mode and no explicit theme is given
- **THEN** the dark colour scheme is used

### Requirement: Brew accent
The theme SHALL keep one crema `primary` accent for app chrome and SHALL set the `tertiary` accent from a brew accent chosen by the caller, so recipe cards, the start button, the timer and ratings take that colour. The design module SHALL NOT know domain types; the caller maps a brew method to an accent.

#### Scenario: Switching accent
- **WHEN** the brew accent changes from amber to orange
- **THEN** `tertiary` changes to the orange colour and `primary` stays the same

### Requirement: Roast is not a theme
The roast level (`RoastLevel`, light to dark) SHALL be shown with a five-segment roast meter and a roast tint on bean thumbnails, and SHALL NOT change the theme accent. A bean whose roast level is unknown SHALL get a neutral thumbnail and no meter.

#### Scenario: Roast shown without colour
- **WHEN** a bean is displayed
- **THEN** its roast level is readable from the number of filled meter segments alone

#### Scenario: Roast unknown
- **WHEN** a bean without a known roast level is displayed
- **THEN** its thumbnail uses a neutral tint that matches none of the roast steps, and no meter is shown

### Requirement: Shared components
The design module SHALL provide the components used across screens (filter chip, static tag, status pill, roast meter, card, nudge card, text and password field, stat value, rating stars to read or to tap, bean thumbnail, stepper, tonal button, rows to add, open or show more, back button) and screens SHALL use them instead of restyling Material parts locally.

#### Scenario: Selected chip
- **WHEN** a filter chip is selected
- **THEN** it is filled with the accent colour and shows a check mark

#### Scenario: Static tag
- **WHEN** a screen shows a fact such as a tasting note as a static tag
- **THEN** the tag cannot be selected or tapped and is not announced as a button

### Requirement: Look of actions
A button of words only SHALL be used only in dialogs and beside messages, such as an error. Elsewhere an action SHALL be an icon, a filled, tonal or outlined button, a stepper, or a row with an icon in the list it belongs to. An action with only an icon MUST have a text for screen readers.

#### Scenario: Pencil
- **WHEN** a screen reader reads the pencil of a recipe on Home
- **THEN** it says that it edits the recipe

#### Scenario: Question
- **WHEN** the app asks to confirm a deletion
- **THEN** the answers are buttons of words
