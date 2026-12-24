# Proposal

## Why

A user can have own brew methods, such as a moka pot, and Home and the log form offer them. The app has no way to add one.

## What Changes

- The screen with recipes also lists the user's own methods.
- A form to add, rename and delete them.

## Capabilities

### Modified Capabilities

- `recipe-editing`: own methods.

## Impact

- App only: `MethodRepository` also writes, on Android without the server too.
