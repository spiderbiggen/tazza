# Proposal

## Why

The app starts on the list of all beans, while the question every morning is what to brew and how. The answer is spread over a bag, a recipe and the last brew, and for anything but espresso there is none.

## What Changes

- Add a Home screen, where the app starts: choose an open bag and a method, and see the recommended recipe with the setting for your grinder and where that comes from. Below it are the latest brews.
- Compute the recommendation in the app from the last brew, the references of the grinder and the recipes.

### Out of scope

- Starting a guided brew and logging other methods than espresso, which come next.
- Choosing a brewer, and editing recipes and references.

## Capabilities

### New Capabilities

- `home`: the screen the app starts on.

### Modified Capabilities

- `recommendation`: recipes, setting sources and freshness are built.
- `recipes`: the recommendation prefers a recipe for the bean and leaves out an unknown temperature.
- `app-navigation`: Home is the first screen in the bar and the one the app starts on.
- `app-login`: Home offers a login.

## Impact

- App only: `domain` (the recommendation), `data` (recipes, own methods, references), `design` (an icon) and `presentation`.
