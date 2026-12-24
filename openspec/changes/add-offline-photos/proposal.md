# Proposal

## Why

The app keeps working without the server, but a photo cannot be added then, the user does not see that something still has to be sent, and nothing is sent until they open the app again.

## What Changes

- A photo that is chosen without the server is kept on the device, shown, and uploaded before the bean or roaster that shows it is sent.
- Edits that wait are sent in the background once the device has a network, also when the app is closed.
- The main screens say how many edits wait, and how many the server refused.

### Out of scope

- Push notifications, and choosing between the two versions of a refused edit.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sync`: photos, sending in the background and the notice.

## Impact

- App only. New dependency: `androidx.work`, on Android.
