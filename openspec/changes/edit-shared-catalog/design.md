# Design

## Context

See `proposal.md` for motivation. Deletes are soft, so foreign keys do not stop a row from being deleted while others refer to it, nor a new row from referring to a deleted one.

## Goals / Non-Goals

**Goals:** no bag, brew or recipe ever refers to a deleted catalog row.

**Non-Goals:** undoing a delete.

## Decisions

### A row in use cannot be deleted

The response is 409, also for admins and also when only the user's own rows refer to it. *Alternative:* delete it anyway and let clients handle the missing bean, which every screen that shows a bag or brew would have to do.

### Triggers refuse new references to a deleted row

An `AFTER` trigger on each referring column locks the row it refers to and fails like a foreign key when it is deleted, so all existing writes answer 422 without changes. Together with the lock that a delete takes, a bag cannot slip in while its bean is being deleted. *Alternative:* check in each write, which is easy to forget in the next one.

### One view tells what is in use

`catalog_use` lists every reference to a catalog row with the user it belongs to. Both rules, "used by others" and "used at all", read it. A new table that refers to the catalog has to be added there and needs the trigger.

### Search is a scan

Each word of `q` has to be somewhere in the name, roaster, origin, process, variety or flavour notes. The catalog of one household needs no index for that.

### `GET /v1/me`

It tells the id and whether the user is an admin. *Alternative:* return them with the token, which would not help devices that are logged in already.

## Risks / Trade-offs

- [Correcting the dial range of a grinder can leave brews outside of it] → They keep their setting, and only a brew that is saved again has to fit.
- [An admin can edit built-in rows] → Migrations only insert those once, so the edit stays.
