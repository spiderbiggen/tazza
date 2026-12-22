# Proposal

## Why

The app stores how each espresso tasted but does nothing with it: the log form repeats the last grind setting even when that shot was sour. The brews, ratings and grinder data needed to suggest the next setting already reach the app.

The specs plan this as an API endpoint. That conflicts with the app having to work from its cache when the server is down, so the logic belongs in the app from the start.

## What Changes

- The app suggests the next grind setting for an espresso from the rating of the latest one: a step finer after sour, a step coarser after bitter, the same after balanced.
- The bean detail screen shows the suggestion with its reason, where the user sees it before grinding.
- The log form keeps starting with the last used setting and offers the suggestion as one tap. A setting the user did not grind at is then never logged unnoticed.
- Recommendations become app behaviour. The planned `GET /v1/recommend`, which was never built, is dropped from the specs.
- A recipe becomes an optional part of a recommendation, so a grind suggestion is complete without one.
- New rule: what is derived from the user's own data is computed in the app. The API stores, validates and syncs that data.

### Out of scope

- Any change to the API.
- Making the app work offline. The suggestion needs no request of its own, but the data it uses still comes from the server until there is a cache.
- Recipes, grind references, bags and freshness, brewers.
- Suggestions for other methods than espresso, which the app cannot log yet.
- Suggesting a dose, yield or time, and using more than the latest brew.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `recommendation`: computed in the app instead of by an endpoint, with an optional recipe; the grind nudge is built, uses only the latest brew and stops at the end of the dial.
- `brew-logging`: the suggestion on the bean detail screen and in the log form.
- `gear`: what the step of a dial means, also for stepless grinders. This records how it already works.
- `recipes`: the scenario for a missing temperature no longer refers to an API response.
- `app-architecture`: where logic on the user's own data lives.

## Impact

- `app/domain`: the nudge rule, the finer direction of a grinder model, and the use cases behind the bean detail screen and the log form.
- `app/data`: maps `finer_is`, which the API already returns.
- `app/presentation`: the bean detail screen, the log form and strings. The design module already has the nudge card.
- No API, database or dependency changes.
