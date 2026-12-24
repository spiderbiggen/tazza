# Proposal

## Why

The API can import the beans of a roaster's shop. The app has no screen for it.

## What Changes

- "From a shop" is a new choice when adding to the catalog. The user enters the address of a shop, sees what it sells, chooses beans and adds them at once.

### Out of scope

- Correcting a bean before it is added. The user can correct it afterwards, as with any bean they added.

## Capabilities

### New Capabilities

- `shop-import`: importing beans from a shop in the app.

### Modified Capabilities

- `catalog-editing`: the choice of what to add.

## Impact

- App only. Requests for an import may take longer than others.
