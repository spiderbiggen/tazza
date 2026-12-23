# Design

## Context

See `proposal.md` for motivation. The data model draft has one endpoint that reads and writes all references of a grinder.

## Decisions

### All references of a grinder are written at once

They are few, they are edited on one screen, and the draft has it this way. The request replaces the whole list, so leaving a method out removes its reference. *Alternative:* a row with an id per reference. That needs a list, a write and a delete for a handful of numbers.

### An offset belongs to a reference

An offset says how far a bean is from the usual setting, so it means nothing without one. It is stored below the reference and disappears with it. It is counted in units of the dial a nudge moves: `fine` on a `coarse_fine` grinder and `main` on others. The API does not check where reference and offset end up together; the app keeps the result inside the range, as it does for a nudge.

### The client says when a reference was set

Moving the burrs makes older references as meaningless as older brews. `set_at` is sent by the client, like `brewed_at`, and a reference from before the grinder's `calibrated_at` does not count. *Alternative:* the time of writing. The whole list is written at once, so changing one reference would make all others look new.

### Writing references updates the grinder

`updated_at` of the grinder changes, so a later sync sees references as part of it.

## Risks / Trade-offs

- [Two devices that edit references at once overwrite each other] → Last write wins, as everywhere.
