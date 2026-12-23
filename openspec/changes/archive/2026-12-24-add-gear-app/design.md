# Design

## Context

See `proposal.md` for motivation. The mockups show one screen, "My gear", with grinders above brewers.

## Decisions

### One form for grinders and brewers

Both have a model, a nickname and notes, and the same rules for saving, retrying and deleting. One view model and screen serve both, through a small interface with an implementation for each. *Alternative:* two copies of the grinder form. They would differ in a few labels and the switch for the burrs.

### The form also corrects

A tap on a grinder or brewer opens the form with its values. The model is shown but cannot change, because its brews hold settings of that model. *Alternative:* a detail screen in between, as for bags. There is nothing to show on it until there are grind ranges.

### Moving the burrs is a switch, not a date

The user turns on "I moved the burrs" and the time of saving is stored. The form says since when settings count. *Alternative:* a date picker. A brew from the same day before the move would then count or not depending on a guess.

### Deleting asks first

As for bags, with the note that the brews stay.

## Risks / Trade-offs

- [The switch is turned on by mistake and saved] → Earlier settings stop counting for suggestions until the next brew. The brews themselves are unchanged, and the time can be corrected with the API.
