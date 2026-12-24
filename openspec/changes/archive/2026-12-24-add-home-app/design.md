# Design

## Context

See `proposal.md` for motivation. The decision that recommendations are computed in the app and not by the API is in the `recommendation` spec.

## Decisions

### Everything is loaded at once

Home loads bags, beans, brews, gear, references, methods and recipes together, and works out the recommendation for each choice from that. Choosing another bag or method therefore needs no loading, and it keeps working once the repositories have a cache. *Alternative:* a load per choice, which makes every tap wait.

### Which recipe

Only built-in and own recipes count; what others share is for browsing later. A recipe for another bean, or for a brewer the user does not own, is left out. Of the rest, one for the bean wins, then one for a brewer the user owns, then an own one over a built-in one, then the one changed last.

### Which grinder

The one of the latest brew with the bean and method, else of the latest brew with the method, else the first. With more than one, the user can choose another.

### The middle of a range is rounded to the dial

22 to 28 clicks starts at 25. The middle of 1 to 30 is 15.5, which becomes 16 on a grinder with steps of 1. On a second dial the start is the middle of that dial.

### An unrated brew still gives a setting

The spec says the setting is unchanged when the latest brew is not rated. So the source is the last brew also then, without a nudge.

### Temperature

It is left out when none of the user's brewers for the method has a known temperature, also when the recipe has one.

### Lists start over after a visit to another main screen

Home is now the only screen that stays below the others, so the bean list no longer keeps its place when the user goes to the bags. It still does when a bean is opened and closed. *Alternative:* a back stack per main screen. That is more to save and test than keeping the place in a list is worth now.

## Risks / Trade-offs

- [A user without a login sees no beans at first] → Home says what it is for, and "Beans" is one tap away.
- [The first load asks the API for ten things] → They run at the same time and are small. The offline cache removes this later.
