# Proposal

## Why

The app recommends a recipe for every method, but can only log an espresso. So the last pour-over never improves the next one.

## What Changes

- The log form takes any brew method, built in or your own, and the brewer. It asks for a yield for espresso, and for water and its temperature for other methods.
- Logging from Home starts with the recommended setting and recipe, and the brew remembers which recipe it was.
- The brews of a bean tell the method, water and temperature.

### Out of scope

- A timer, which comes next.
- Correcting or deleting a brew in the app.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `brew-logging`: any method, brewers, and a form that starts from a recommendation.
- `home`: every method can be logged.

## Impact

- App only: `domain`, `data` and `presentation`. The API has all fields already.
