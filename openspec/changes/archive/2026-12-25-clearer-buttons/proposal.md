# Proposal

## Why

Most actions in the app are coloured words. They do not look like something to tap, and Home and the card of a bag have several next to each other that look equally important. Deleting a bag is as easy to hit as finishing it.

## What Changes

- Text buttons stay in dialogs and messages. Elsewhere an action is an icon, a filled or outlined button, a stepper, or a row of the list it belongs to.
- Home changes the amount of coffee with a stepper around it, and has starting and logging a brew next to each other, the same for every method.
- A bag is deleted from its form instead of its own screen, like recipes and gear.
- Recipes, methods, grinders and brewers are added with a plus beside their heading.

## Capabilities

### Modified Capabilities

- `design-system`: what an action looks like, and the new components.
- `home`: logging next to starting a brew, and the stepper for the coffee.
- `bag-tracking`: where a bag is deleted.
- `recipe-editing`: where a recipe is added.
- `gear-management`: where gear is added.

## Impact

- The app and the admin view. The API stays the same.
