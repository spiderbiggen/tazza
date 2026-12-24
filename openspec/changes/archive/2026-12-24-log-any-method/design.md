# Design

## Context

See `proposal.md` for motivation. The form was made for espresso: its starting values came from espressos only.

## Decisions

### A start per method, loaded at once

`GetBrewStart` replaces `GetEspressoStart` and returns the starting values for each method, so changing the method needs no loading. *Alternative:* a load per method, which makes a tap wait and can fail half-way through a form.

### Home hands over a plan

The navigation key of the log form can hold a `BrewPlan`: the method, recipe, grinder setting and amounts that Home showed. The form is then filled with what the user saw, also when the app is ended in between. The timer will hand over the same plan with the time added. *Alternative:* work out the recommendation again in the form, which can differ from what was on screen.

### Fields that do not apply are hidden and not stored

Water and yield are never both asked for. The temperature is not asked for when the chosen brewer has none that is known, or for espresso without a brewer. What was typed in a field before it was hidden is not sent.

### Changing the method lets go of the recipe

The recipe, water and temperature belong to the method, so they are cleared. The dose is kept when the user typed it, as when changing the grinder.

## Risks / Trade-offs

- [The brew remembers a recipe also when the user changed every value] → It tells what the user started from; the values themselves are stored next to it.
