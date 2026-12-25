# Proposal

## Why

Looking up a brew opens a long form. A bean that was searched for has to be typed again to add it. The catalog asks what to add even when it only shows beans.

## What Changes

- A brew opens on a screen to read, with a button to correct it.
- A new bean starts with the name that was searched for when a bag is added.
- Adding something while the catalog shows one kind opens the form for that kind. The forms say that others can use what is added.

## Capabilities

### Modified Capabilities

- `brew-logging`: a screen to read a brew, from which it is corrected.
- `home`: what the latest brews open.
- `bag-tracking`: the name of a new bean.
- `catalog-editing`: adding the kind that is shown.

## Impact

- The app and the admin view. The API stays the same.
