# Design

## Context

See `proposal.md` for motivation. `design/mockups.html` has the chooser and the forms. The API decides who may change a row, see `catalog`.

## Decisions

### One form for three kinds

Roasters, grinder models and brewer models share one screen and view model, with a store for each kind that knows its fields, as the form for own gear does. The bean form stays on its own: it has choices to load.

### Required fields follow the API

The mockups ask only for a name. A grinder model without its dial would make every setting and recommendation for it a guess, so the API requires the dial and the form does too. It starts with the usual values: from 0, in steps of 1, and lower is finer. A brand is required as well, because the catalog shows and searches brand and model together.

### Show the button to who may change the row

The app reads the user with `GET /v1/me` and shows an edit button to the creator and to admins. Whether someone else uses the row is only known to the server; its refusal is explained in the form. *Alternative:* a flag in each row of the API, which would make the public lists differ per user.

### Values the form does not show stay

A `PUT` replaces the whole row. The form keeps the burr tag of a grinder model as it was loaded and sends it back.

### One signal for changes in the catalog

The repositories announce a change of any shared row through one `CatalogChanges`, and the catalog and the gear form load again after it. It replaces the signal of the bean repository.

## Risks / Trade-offs

- [A dial that is entered wrong gives wrong advice for everyone with that grinder] → The creator can correct it until others use it, and an admin always.
