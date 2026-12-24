# brew-timer Specification

## Purpose

The timer that guides the user through a recipe while brewing.

## Requirements

### Requirement: Timer
The timer SHALL show the time since the start, the time of the recipe, and a ring that fills up to it. The user SHALL be able to start, pause, resume and reset it. It SHALL keep counting past the recipe time until the user pauses. The buttons MUST be at least 64 dp high.

#### Scenario: Pause and resume
- **WHEN** the user pauses at 0:40, waits a minute and resumes
- **THEN** the timer goes on from 0:40

#### Scenario: Slow drawdown
- **WHEN** the recipe takes 2:45 and the brew is not done by then
- **THEN** the ring is full and the timer goes on

### Requirement: Time while the app is away
The timer SHALL show the right time after the app was in the background, and on Android also after the system ended the app.

#### Scenario: App ended
- **WHEN** the timer runs at 0:30, the system ends the app, and the user returns 20 seconds later
- **THEN** the timer runs at 0:50

### Requirement: Steps
The timer SHALL show the current step with its note and the weight to reach, what the scale should show now, and the next step with its time. All steps of the recipe SHALL be listed, with those that are done marked in a way that does not rely on colour. A recipe without steps SHALL show the time only.

#### Scenario: First pour
- **WHEN** the everyday pour-over runs at 0:45
- **THEN** the screen says to pour to 150 g, and that the next pour is at 1:25

#### Scenario: No steps
- **WHEN** the recipe has no steps
- **THEN** the timer shows the time without a step

### Requirement: Screen stays on
The screen SHALL stay on while the timer is shown.

#### Scenario: French press
- **WHEN** the timer runs for four minutes without a touch
- **THEN** the screen is still on

### Requirement: From timer to log
When the timer is paused or past the recipe time, the user SHALL be able to log the brew. The log form SHALL start with the recommended values and the measured time in whole seconds. After saving, Home SHALL be shown.

#### Scenario: Log after a pause
- **WHEN** the user pauses at 2:52 and logs the brew
- **THEN** the form has a time of 172 s

#### Scenario: Back from the form
- **WHEN** the user goes back from the form without saving
- **THEN** the timer is shown with the same time
