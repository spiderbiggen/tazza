# Proposal

## Why

The Wasm build shows the whole app to anyone. The design wants a small tool for the shared catalog that only an admin can use, and it is not published.

## What Changes

- The web page asks for a login and refuses who is not an admin.
- It shows the catalog, and leads straight to the forms to add and correct beans, roasters and models. Bags, brews and gear are left out.
- Releases publish it as an image, to serve on the host of the API.

### Out of scope

- Merging duplicates, which the design leaves for later.
- Managing users. There are no endpoints for it.

## Capabilities

### New Capabilities

- `admin-view`: what the web page does and for whom.

### Modified Capabilities

- `releases`: its image is published.

## Impact

- App: a second root next to the one of the phone, made of the same screens. A new image, `tazza-admin`.
