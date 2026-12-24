# Proposal

## Why

A recipe says when to pour how much, but the user has to keep a timer next to it and remember the steps with wet hands.

## What Changes

- Home can start a brew: a timer with a ring, the current step and what the scale should show, and the list of steps.
- When done, the log form opens with the recommended values and the time that was measured.

### Out of scope

- Sounds, vibration and notifications.
- Timers without a recommendation from Home.

## Capabilities

### New Capabilities

- `brew-timer`: the guided timer.

### Modified Capabilities

- `home`: starting a brew.

## Impact

- App only: a ring in `design`, and the timer in `presentation`.
