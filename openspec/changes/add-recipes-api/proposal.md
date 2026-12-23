# Proposal

## Why

The app can say how to change the grind of the last brew, but not how to brew: there are no recipes. Without them there is also no starting point for a bean that was never brewed, and no way to use a brew method that is not built in.

## What Changes

- Add recipes: dose, target weight, temperature, time, steps, rest window, notes, and a grind range per grinder model. A recipe can be made for one bean or one brewer model.
- Ship a recipe for each built-in method, one of them for the Bambino Plus, with ranges for the built-in grinders.
- Let a user add, replace and delete own recipes and share one with everyone.
- Let a user add, rename and delete own brew methods.
- Let a brew refer to the recipe it followed.
- Add the Comandante C40 MK4, the 1Zpresso J-Ultra and the Eureka Mignon Specialità to the built-in grinders.

### Out of scope

- Grind references and offsets per bean, which come next.
- Choosing a recipe, which the app does (`recommendation`).
- Screens for recipes and methods.

## Capabilities

### Modified Capabilities

- `recipes`: built, except what the recommendation does with recipes.
- `catalog`: more built-in grinders, and built-in recipes.
- `brews`: a brew can refer to a recipe, and its method can be one of the user's own.
- `gear`: a recipe for a brewer without a known temperature has none.
- `auth`: public recipes can be read without a token.

## Impact

- API: a migration, `recipes` endpoints and own `methods` endpoints, and an optional field on brews.
- App: only the generated client changes. The list of grinder models gets longer.
