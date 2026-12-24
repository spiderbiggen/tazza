# Proposal

## Why

The app has no way to log out, and the export of the API can only be reached with a command line.

## What Changes

- Home gets a button to a new Account screen, which says who is logged in.
- The screen saves an export where the user chooses: everything, the brew log for a spreadsheet, or the photos.
- The screen logs out, after a question that says what is lost.

### Out of scope

- Changing a password and a list of the devices that are logged in. The design has no screen for them.

## Capabilities

### New Capabilities

- `account`: the Account screen with the export and the logout.

### Modified Capabilities

- `app-api-client`: a screen offers the logout.

## Impact

- App: a new screen, and an export repository in `domain` and `data`.
