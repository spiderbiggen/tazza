# Design

## Context

See `proposal.md` for motivation. Recipes are data; the app computes what follows from them, such as a ratio or the middle of a range.

## Decisions

### Public and own rows have separate endpoints

`GET /v1/recipes` and `GET /v1/methods` need no token and return what everyone may see. `/v1/me/recipes` and `/v1/me/methods` hold the caller's own. This is how grinder models and own grinders already work, and a response never depends on whether a token was sent, so it can be cached. *Alternative:* one endpoint that adds own rows when there is a token. An expired token would then either break public reads or silently hide rows.

### A recipe is written as a whole

Steps and grind ranges are part of the recipe and are replaced with it by one `PUT`, so a recipe can never be half saved and syncs as one row. Steps are a JSON column, because nothing refers to a step. Ranges are a table, because they refer to grinder models.

### A grind range is about the main dial

A range is the lowest and highest setting of the main dial. On a `coarse_fine` grinder the fine dial is for small corrections, so a start in its middle is good enough. *Alternative:* a range per dial, which nobody would fill in.

### Target weight without a unit of its own

`target_g` is the drink out for a method of category `espresso` and the water in for all others, as in the data model draft.

### Deleting keeps what refers to it

A deleted method or recipe disappears from the lists. Brews and recipes that refer to it stay, but cannot be saved again with that reference. This is the rule for gear and bags too.

### Where the built-in values come from

Doses, weights, times and steps are those of the mockups. The ranges of the Comandante for filter methods and of the Eureka also come from there. Its espresso range, the 1Zpresso ranges and the Smart Grinder Pro ranges come from published grind charts, which differ from each other. There is no AeroPress range for the Smart Grinder Pro and no French press range for the Eureka, because none was found. The 1Zpresso counts single clicks from zero, so 1.1.0 on its dial is 110.

## Risks / Trade-offs

- [Ranges are starting points and depend on how a grinder was zeroed] → The nudges take over after the first brew. A wrong range can be fixed by a later migration.
- [Everyone can see every public recipe] → There are few users, who are added by hand. The app decides which ones to show.
