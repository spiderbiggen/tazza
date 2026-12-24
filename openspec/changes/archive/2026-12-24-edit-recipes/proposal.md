# Proposal

## Why

The design says that built-in recipes are copied to edit, and that a recipe can be dialed in for one bean. The API can store such recipes, but the app only reads them.

## What Changes

- A screen with the user's own recipes and the built-in ones.
- A form to add, copy, correct and delete own recipes, with everything a recipe can hold.
- Home opens the recommended recipe in that form.

## Capabilities

### New Capabilities

- `recipe-editing`: the recipes in the app and the form for them.

### Modified Capabilities

- `home`: changing the recommended recipe.

## Impact

- App only: `RecipeRepository` also writes, and own recipes can be changed without the server on Android.
- The form offers sharing, because `is_public` would otherwise be lost or stay unreachable. The app does not show what others share.
