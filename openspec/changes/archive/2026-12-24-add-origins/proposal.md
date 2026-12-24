# Proposal

## Why

A bag often names a region, such as Yirgacheffe, and not the country that the catalog filters on. The design has a reference table of origins for this, taken from the Coffee Quality Institute.

## What Changes

- `GET /v1/origins?q=` lists countries and regions that coffee comes from.
- While the user types the origin of a bean, the app suggests countries, also by the name of a region.

### Out of scope

- Storing the region of a bean. A bean has an origin country, and its region can go in the notes.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `catalog`: origins are built.
- `data-entry`: suggestions for the origin of a bean.

## Impact

- API: a new table `origin` with its rows, and one route. App: the bean form.
- `api/THIRD_PARTY.md` has the licence of the data.
