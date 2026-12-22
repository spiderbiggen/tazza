# Design

## Context

See `proposal.md` for motivation. What shapes the approach:

- The data model draft from 2026-12-15 already describes grinders, units, methods and brews. This change follows it, except where a decision below says otherwise.
- Rows with client-made ids are created and replaced with `PUT`, as settled in `write-with-put`. Grinders and brews are the first personal resources to use it, so another user's row is a 404, also for an admin.

## Goals / Non-Goals

**Goals:** tables that fit the `sync` spec and the later log form without a rewrite.

**Non-Goals:** columns or endpoints for things that do not exist yet.

## Decisions

### Tables

```
method        (id, name, category)                         category: espresso | filter | immersion | other
grinder       (id, brand, name, aliases text[], burr_tag?,
               setting_type, finer_is,                     single | clicks | coarse_fine;  lower | higher
               min_main, max_main, step_main,
               min_fine?, max_fine?, step_fine?,
               created_by?)
user_grinder  (id, owner_id, grinder_id, nickname?, calibrated_at?, notes?)
brew          (id, owner_id, brewed_at, bean_id, user_grinder_id, method_id,
               dose_g, grind_main, grind_fine?,
               yield_g?, water_g?, water_temp_c?, time_s?,
               rating?, score?, taste_tags text[], notes?)
```

All four have `created_at`, `updated_at` and `deleted_at`. The index `brew (owner_id, bean_id, user_grinder_id, method_id, brewed_at DESC)` serves the history and later the nudge.

- **Bag, brewer and recipe columns are left out.** Their tables do not exist, so the columns could not have foreign keys. They are nullable, so adding them later is a plain `ALTER TABLE`.
- **Numbers are `double precision`.** They are measurements shown with one decimal and never summed as money. `numeric` would need a decimal library in Rust and a string in JSON for no visible gain.
- **`calibrated_at` is a timestamp**, not a date as in the draft. Someone who moves the burr brews again the same day, and a date cannot separate those brews.
- **Method and grinder model ids are fixed UUIDs in the migration**, so they are the same in every database. The app finds espresso by `category`, never by a hard-coded id.
- **A category groups methods; brews refer to the method.** Espresso is `espresso`, pour-over is `filter`, and French press and AeroPress are `immersion`. AeroPress also presses through a filter, but most of the brewing happens while it steeps.
- **Built-in rows have no `created_by`.** The migration runs before the first user exists. The column is nullable on `grinder` for that reason, and `method` gets one with custom methods.

### Finer direction and aliases on the model

`finer_is` belongs to the model, because it is a property of the machine. It covers both dials of a `coarse_fine` grinder until a grinder turns up where they differ.

Sage and Breville sell the same grinder. One row with `aliases` keeps its brews and settings together. *Alternative:* a row per brand, which splits one machine in two and leaves users to guess which to pick.

### The Smart Grinder Pro is `single`

Seeded as brand "Sage", name "the Smart Grinder Pro", alias "Breville the Smart Grinder Pro", conical burr, 1 to 60 in steps of 1, lower is finer.

It also has an adjustable upper burr, which could make it `coarse_fine`. That adjustment is made once to bring espresso into the dial's range, so storing it on every brew adds a field that never changes. Moving it means updating `calibrated_at`, and the burr number can go in the unit's `notes`.

### Checking a grind setting

The application layer checks a brew's setting against the grinder model: inside the range, with `fine` present exactly when the type is `coarse_fine`. The step is not enforced, because people do stop between two marks. A database constraint cannot do this, since the range is in another table.

A grinder that does not exist and one that belongs to someone else give the same 422, so ids of other users cannot be probed.

## Risks / Trade-offs

- [The brew log is the first data that cannot be recreated, and there are no backups] → Make a manual `pg_dump` part of the rollout, and do the `ops` backup requirement soon after.
- [Adding a grinder and logging a brew need requests by hand] → Document the exact commands in `README.md`.

## Migration Plan

1. Take a `pg_dump` of the production database.
2. Release. The API applies the migration at startup, and it only adds tables.
3. Add the user's grinder and log one brew with the documented requests.

An older image refuses to start on a database with a migration it does not know, so problems after the release are fixed forward rather than by going back a version.
