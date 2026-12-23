# Proposal

## Why

The app knows which coffee was brewed, but not from which purchase. Without a roast date it cannot say whether a coffee is still resting or past its peak, and without a weight it cannot tell how much is left.

## What Changes

- Add bags: one purchase of a bean, with its roast date, purchase date, weight, price, and the dates it was opened and finished.
- List, add, replace and delete own bags.
- Let a brew name the bag it was made from.
- Block a user from editing their own bean once another user's bag or brew refers to it.

### Out of scope

- Screens for bags. They follow in the next change.
- Grams left in a bag. The app works that out from the weight and the brews.
- Freshness of a bag, which needs the rest window of a recipe.
- A currency for the price, and photos of bags.
- Deleting other rows than bags.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `gear`: bags are built, and own bags can be managed.
- `brews`: a brew can refer to a bag.
- `catalog`: a bean that others use can only be edited by an admin.

## Impact

- API: a `bag` table, `/v1/bags` endpoints, `bag_id` on brews, and the check on bean edits. `api/openapi.json` changes.
- App: the generated client gains the new types, and `:data` depends on `kotlinx-datetime` for their dates. No behaviour changes.
