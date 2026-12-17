# Design System Specification

## Purpose
The shared theme and reusable components every screen of the app is built from.

## Requirements

### Requirement: Shared theme
The app SHALL provide one `TazzaTheme` in a shared module that supplies light and dark Material 3 colour schemes, shapes, typography and spacing, and every screen SHALL be built inside it.

Status: partial. The theme wraps the placeholder screen only (no real screens yet), and the Fredoka and Nunito font files are not bundled, so text uses the platform font.

#### Scenario: Theme follows the system
- **WHEN** the device is in dark mode and no explicit theme is given
- **THEN** the dark colour scheme is used

### Requirement: Brew accent
The theme SHALL keep one crema `primary` accent for app chrome and SHALL set the `tertiary` accent from a brew accent chosen by the caller, so recipe cards, the start button, the timer and ratings take that colour. The design module MAY depend on the domain module for basic value types such as `RoastLevel` but SHALL NOT depend on the data layer or know richer domain models; the caller maps a brew method to an accent.

#### Scenario: Switching accent
- **WHEN** the brew accent changes from amber to orange
- **THEN** `tertiary` changes to the orange colour and `primary` stays the same

### Requirement: Roast is not a theme
The roast level (`RoastLevel`, light to dark) SHALL be shown with a five-segment roast meter and a roast tint on bean thumbnails, and SHALL NOT change the theme accent.

#### Scenario: Roast shown without colour
- **WHEN** a bean is displayed
- **THEN** its roast level is readable from the number of filled meter segments alone

### Requirement: Shared components
The design module SHALL provide the components used across screens (filter chip, status pill, roast meter, card, nudge card, text field, stat value, rating stars, bean thumbnail, stepper) and screens SHALL use them instead of restyling Material parts locally.

#### Scenario: Selected chip
- **WHEN** a filter chip is selected
- **THEN** it is filled with the accent colour and shows a check mark
