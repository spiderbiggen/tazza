# Proposal

## Why

A recommendation can prefer a recipe made for the user's brewer, but someone with two brewers for one method cannot say which one they use. The recipe and the temperature are then a guess.

## What Changes

- Home lets the user choose between their brewers for the method, and starts with the one of the latest brew.
- The recipe and the temperature follow that brewer, and the log form starts with it.

## Capabilities

### Modified Capabilities

- `home`: a choice of brewer.
- `recommendation`: made for one brewer. The part that was not built is done.

## Impact

- App: `recommend` in `domain`, Home and the plan that goes to the timer and log form.
