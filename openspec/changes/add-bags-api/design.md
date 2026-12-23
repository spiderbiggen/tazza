# Design

## Context

See `proposal.md` for motivation. The data model draft has `POST /beans/{id}/bags` and `PATCH /bags/{id}`, from before rows with client-made ids moved to `PUT` (see `ops`).

## Decisions

### One flat resource

`GET /v1/bags`, optionally with `bean_id`, and `PUT` and `DELETE /v1/bags/{id}`, like brews. *Alternative:* nest them under a bean as in the draft. The app needs all bags for its list, and a nested path would add a second way to say which bean a bag is of.

### The bean of a bag is fixed

Changing it is a 422, as for the model of a grinder. A brew names both its bean and its bag, so a bag that moves to another bean would contradict its brews. *Alternative:* store only the bag on a brew. Brews without a bag have to be possible.

### Only the bean is required

A bag can be added with nothing but its bean, because the roast date is not always printed and someone may not care about the price. Dates are calendar dates without a time or zone. The price is a whole number of cents, without a currency, because the app is used in one country for now.

### Deleting keeps brews

A deleted bag disappears from the list. Its brews keep their `bag_id`, because the log must not change when gear does. A new or replaced brew cannot refer to a deleted bag.

### Blocking edits counts brews too

The draft says a user may edit their own shared rows until another user references them. A brew is such a reference as much as a bag. The bean row is locked before the check, and adding a bag or a brew takes a conflicting lock through its foreign key, so a bag cannot slip in between.

## Risks / Trade-offs

- [Someone who made a typo in a bean cannot correct it once another user has a bag of it] → An admin can. This is what the draft asks for.
- [A brew whose bag was deleted cannot be replaced without clearing the bag] → The app clears it. Rare, because finished bags are marked as finished, not deleted.
