# Proposal

## Why

The API will be reachable from the internet, where passwords are guessed automatically. Hashing is slow on purpose, so many logins also keep the server busy.

## What Changes

- The token endpoints take 10 requests at once from one address, and then one more every 6 seconds. Above that they respond 429.
- A setting names the header in which the proxy puts the address of the client.
- The app says that there were too many attempts, instead of an unknown error.

### Out of scope

- Limits on public reads. The design leaves those to the edge of Cloudflare.
- Locking an account after wrong passwords, since that lets anyone lock out a user.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `auth`: the token endpoints are limited.
- `app-login`: a message for too many attempts.

## Impact

- API: a 429 response on two routes. App: a new error.
