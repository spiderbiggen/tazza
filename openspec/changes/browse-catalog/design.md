# Design

## Context

See `proposal.md` for motivation. `design/mockups.html` has the screen. The API can search and filter beans, but not the rest of the catalog.

## Decisions

### Search and filter on the device

The app loads the whole catalog and narrows it itself. The catalog is small, typing gives results at once, and it keeps working when the app has a cache for use without a connection. *Alternative:* `GET /v1/beans?q=`, which costs a request per letter and does not cover the rest.

### Say when a part is missing

When the beans cannot be loaded, the screen shows the error. When only roasters, grinders or brewers fail, the rest is shown with a line that says a part is missing, so an absent row is not taken for one that is not in the catalog.

### Three roast groups

The filter offers light, medium and dark, as in the mockups. Medium-light counts as light and medium-dark as dark: roasters do not agree on five levels, and a filter that is too narrow hides beans.

### Origins and processes as they were entered

Both are free text. The filter offers what is in the catalog and treats values that differ only in case as the same. "Blend" is one of the origins, because that is what a blend shows as its origin.

### A roaster leads to its beans

Tapping a roaster shows the beans with its name in the search field. The user sees why the list is short and can clear it like any search.

## Risks / Trade-offs

- [The app downloads the whole catalog] → It is a few kilobytes per hundred rows, and is loaded once per start and after a change.
