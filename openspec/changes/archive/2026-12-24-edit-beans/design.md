# Design

## Context

See `proposal.md` for motivation. Roasters, grinders and brewers can already be corrected, see `catalog-editing`; the same rules for who may change what go for beans.

## Decisions

### The same form for new and existing beans

The form starts with the stored bean instead of empty. When the bean has a roaster whose name cannot be loaded, the form is not shown but a retry is: with an empty field, saving would take the roaster off the bean without the user knowing.

### Edit from the detail, not from the list

A bean row already has a button to add a bag. The detail is one tap away and shows what there is to correct.

### Keep a roast level the app does not know

The API takes any text as roast level. A `PUT` replaces the whole bean, so the app keeps a level that it cannot show and sends it back, unless the user chooses another.

## Risks / Trade-offs

- [A tasting note that has a comma, stored with the API, becomes two notes when the bean is corrected] → Accepted: the form separates notes by commas, and the user sees them before saving.
