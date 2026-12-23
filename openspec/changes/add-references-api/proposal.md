# Proposal

## Why

Someone who knows that espresso is 12 on their grinder has nowhere to say so. A bean that was never brewed then starts in the middle of a recipe's range, or without a setting.

## What Changes

- Let a user store per brew method which setting they normally use on an own grinder, and per bean how far to move from it.

### Out of scope

- Using the references for a suggestion, and screens to change them. The app does both later.

## Capabilities

### Modified Capabilities

- `gear`: grind references are built.

## Impact

- API: a migration and `GET` and `PUT /v1/me/grinders/{id}/references`.
- App: only the generated client changes.
