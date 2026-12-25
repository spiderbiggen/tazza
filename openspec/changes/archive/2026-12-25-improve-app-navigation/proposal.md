# Proposal

## Why

Screens fade into each other, and shrink during the back gesture. Adding a bag leads to the whole catalog, where it is not clear what to do. A brew on Home opens its bean instead of the brew.

## What Changes

- A screen that opens slides in from the right, and slides out again on the way back, along with the finger during the back gesture. The main screens change at once.
- "Add bag" on Home and My bags asks which bean it is. A bean that is not in the catalog can be added on the way.
- A brew on Home opens that brew.

## Capabilities

### Modified Capabilities

- `app-navigation`: how screens move.
- `bag-tracking`: choosing the bean for a new bag.
- `home`: what the latest brews and "Add bag" open.

## Impact

- The app only. A brew opens in the form that also corrects it, as it does from its bean and bag.
