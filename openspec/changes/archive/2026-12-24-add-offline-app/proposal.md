# Proposal

## Why

Coffee is made in kitchens with poor reception, and the server is a computer at home. The app must keep working when it cannot reach the server.

## What Changes

- The Android app keeps the user's bags, brews, gear, recipes and the catalog on the device, and shows them when the server cannot be reached.
- What the user adds or changes without the server is stored on the device and sent later, with the time of the edit.

### Out of scope

- Photos that are chosen without the server, a notice about edits that wait, and sending them while the app is closed. They are the next change.
- The admin view in the browser. It keeps no data on purpose and needs the server.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sync`: the app side of working offline.

## Impact

- App only: `data` gets a store, a synchronizer and repositories that use them; `androidApp` loads them. Screens do not change.
