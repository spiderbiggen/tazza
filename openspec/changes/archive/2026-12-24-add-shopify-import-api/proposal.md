# Proposal

## Why

Adding every bean of a roaster by hand is slow. Many roasters run their shop on Shopify, which publishes its products as `products.json`.

## What Changes

- `POST /v1/imports/shopify` reads the feed of a shop and returns a preview: the roaster, and for each product what could be read about the bean. Nothing is saved.
- `POST /v1/imports/shopify/{id}/commit` saves the beans that were chosen, with their photos, and the roaster when it is new.

### Out of scope

- The screens in the app, which follow in the next change.
- Shops that do not run on Shopify, and shops that only answer browsers.

## Capabilities

### Modified Capabilities

- `catalog`: the import is built and described in full.

## Impact

- New API dependencies: `reqwest` and `futures-util`.
- The server makes requests to addresses that users enter, only over HTTPS and only to public addresses.
