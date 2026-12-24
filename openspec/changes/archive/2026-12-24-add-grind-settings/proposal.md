# Proposal

## Why

A grinder's usual setting per method is where a recommendation starts for a new bean, but the app can only read it. The design shows it in Gear, with the range that suits each method.

## What Changes

- Each grinder in Gear has a screen with, per method, the range that the recipes give for its model and the user's usual setting. The user can set, step and remove it.
- It also works without the server, like the rest of Gear.

## Capabilities

### Modified Capabilities

- `gear-management`: grind settings of a grinder.

## Impact

- App: a new screen, `GrinderRepository.saveReferences`, and the references among the edits that can wait. The API has the endpoint already.
