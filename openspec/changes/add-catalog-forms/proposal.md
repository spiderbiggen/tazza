# Proposal

## Why

A roaster, grinder or brewer that is not in the catalog can only be added with the API, and a mistake in one can only be corrected there.

## What Changes

- "Add to catalog" leads to a choice of four forms: a bean, a roaster, a grinder model or a brewer model.
- What the user added, or anything for an admin, can be corrected and deleted from the catalog until someone else uses it.
- The form for own gear leads to the form for a model that is not listed.

### Out of scope

- Correcting and deleting beans: the next change.
- Photos.

## Capabilities

### New Capabilities

- `catalog-editing`: adding, correcting and deleting shared rows from the app.

### Modified Capabilities

- `catalog-browsing` and `bean-browsing`: the catalog offers to add more than beans, and follows every change.
- `data-entry`: a model that is not listed.

## Impact

- App only: a new form in `presentation`, and saving models, deleting and reading the user in `domain` and `data`.
