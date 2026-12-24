# Proposal

## Why

The catalog holds roasters, grinders and brewers next to beans, but the app only lists beans, and a longer list cannot be searched or narrowed.

## What Changes

- The bean list becomes a catalog of beans, roasters, grinders and brewers, with a search and a choice of what to show.
- Beans can be narrowed by roast, origin, process, flavour and whether they are in the user's bags.
- A bag of a bean, or an own grinder or brewer, can be added straight from its row.

### Out of scope

- Adding, changing and deleting roasters, grinder models and brewer models: the next change.
- Scanning a barcode and photos.

## Capabilities

### New Capabilities

- `catalog-browsing`: the catalog screen with its search and filters.

### Modified Capabilities

- `bean-browsing`: the list, its empty state, failures and adding move to the catalog. What a row of a bean shows stays.
- `app-navigation`: the main screen is called "Catalog".

## Impact

- App only. It uses endpoints that exist.
