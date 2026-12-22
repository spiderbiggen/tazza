# Design

## Context

See `proposal.md` for motivation. What shapes the approach:

- `GetEspressoStart` already loads the methods, grinder models, own grinders and all brews for the log form, and picks the last setting per grinder.
- `BeanDetailViewModel` loads the bean once, and its brews again each time the screen is shown.
- The API returns `finer_is` for a grinder model, but `BrewMapping.kt` drops it.
- Repositories read from the API. A cache is planned in the `sync` spec.

## Goals / Non-Goals

**Goals:** one implementation of the rule for both screens and both platforms, which stays as it is when the repositories get a cache.

**Non-Goals:** a general recommendation type with room for recipes and references. It comes with the first of those.

## Decisions

### The rule is a pure function in `domain`

It takes the user's grinder, its model and the brews, and returns the suggestion or nothing. A suggestion holds the last setting, its rating, the suggested setting and whether the end of the dial was reached. The direction and the texts follow from those in `presentation`.

```
 repositories (API now, cache later)
        |
        v
 use cases --> nudge rule (no I/O)
        |
        +--> bean screen: card with setting and reason
        +--> log form:    offer next to the last setting
```

An unrated latest brew gives no suggestion. The form then repeats its setting, as it does now.

*Alternative:* `GET /v1/recommend`, as the specs planned. It would have to move to the app for offline use, and would load data the app already has.

### Only the latest brew counts

An older rating may belong to another setting, so skipping an unrated brew could suggest a change that was already made. This also replaces the planned rule that a two-dial grinder only looks at brews with the same `main`: with one brew there is nothing to compare.

*Alternative:* weigh the last few brews. It smooths out one bad shot, but is harder to explain in one line, and there is no data yet to tune it on.

### Show it on the bean screen, offer it in the form

```
 Bean screen                      Log form
 +---------------------------+    +---------------------------+
 | Next grind: 13            |    | Grind   ( - )  14  ( + )  |
 | One step finer, the last  | -> | Suggested: 13   [ Use ]   |
 | one at 14 was sour        |    |                           |
 +---------------------------+    +---------------------------+
```

It is not settled whether the form is opened before grinding or after the shot. Keeping the last setting in the form is safe for both: an unnoticed prefill of 13 after grinding at 14 would log a wrong setting, and the next suggestion would build on it. The cost is one tap for those who follow the suggestion.

*Alternative:* start the form with the suggestion. This is a small change later if "Use" turns out to be tapped every time.

### A use case for the brews of a bean

The bean screen's brews and suggestion come from one new use case, which loads the bean's brews, methods, models and own grinders side by side. When only the brews load, it returns them without a suggestion, like the existing use cases treat missing names. The view model keeps reloading it when the screen is shown, so the suggestion follows a saved brew.

*Alternative:* call `GetEspressoStart` from the bean screen. It would load the bean and the brews a second time.

`GetEspressoStart` adds the suggestion to each `GrinderStart`, so choosing another grinder needs no load.

### Stepping moves to `domain`

The nudge moves a dial like the stepper's buttons do. `stepUp` and `stepDown` therefore move from `presentation` to `DialRange`'s side in `domain`, and both use them.

### A nudge is one step of the dial

The step is the smallest change worth making, in the dial's own units, so a stepless grinder has one too. It sizes both the stepper's buttons and the nudge.

*Alternative:* a separate nudge size per grinder model. It is needed once a grinder has clicks too fine to taste, where the buttons should still move one click. It can be added as an optional field without changing stored brews, so it waits for such a grinder.

*Alternative:* nudges in micrometres for every grinder. The figure usually describes burr movement or burr gap, so the same number can give a different grind on other burrs, and it would need reliable data for every model.

## Risks / Trade-offs

- [One step is too small to taste on a grinder with very fine clicks] → Accepted for now; the only model so far has a step of one click. A nudge size per model solves it later.
- [Some dials have no numbers or turn more than once] → Not solved here. Such a grinder has no setting to log either.
- [Taste depends on more than grind: dose, yield and time also change it] → The reason is always shown, and nothing is changed without the user.
- [One odd shot moves the suggestion] → It is one step, and the next rating corrects it.
- [Two more kinds of data load with the bean screen's brews] → They load side by side and their failure only drops the suggestion. A cache removes the cost.
