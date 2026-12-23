# Design

## Context

See `proposal.md` for motivation. Brewers follow the same split as grinders: a shared model, and a personal unit that refers to it.

## Decisions

### Temperature control is about the brew, not the device

`none` means that nobody knows the temperature, as for a Bambino Plus. `fixed` is a machine with one known setting. `adjustable` means the user chooses it, also when that is done with the kettle. So a V60 is `adjustable`. *Alternative:* call a V60 `none`, as one of the mockups does, because the cone heats nothing. Then its recipes could not have a temperature, although it matters most there.

### The type of a brewer is a method category

`espresso`, `filter`, `immersion` or `other`, the same as for methods, so the app can offer the brewers that fit a method. *Alternative:* link a model to methods. An AeroPress does more than one, and custom methods will be personal while models are shared.

### A brew may name any own brewer

The API checks that the brewer belongs to the caller, not that its type fits the method. Someone who brews a V60 recipe in a Clever dripper should be able to log that.

### The model of a brewer is fixed

Changing it is a 422, as for a grinder, because brews refer to it.

### Deleting gear keeps brews

The same rule as for bags: a deleted grinder or brewer disappears from the list and its brews keep their reference. A new or replaced brew cannot refer to it.

## Risks / Trade-offs

- [A brew made with a deleted grinder or brewer cannot be replaced as it is] → For a brewer the app can clear it. A grinder is required, so the brew stays as it was logged.
