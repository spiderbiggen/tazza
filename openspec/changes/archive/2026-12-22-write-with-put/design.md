# Design

## Context

See `proposal.md` for motivation. Beans and roasters are created from client-generated ids with `POST`, which answers a repeated id with 409. Beans are edited with `PUT`; roasters cannot be edited.

## Goals / Non-Goals

**Goals:** one write rule that is safe to retry and that personal resources and sync can use as well.

**Non-Goals:** detecting that a write is based on an outdated version of the row.

## Decisions

### Creating and replacing with PUT

Every row whose id the client makes is written with `PUT /v1/<resource>/{id}`: 201 when it is new, 200 when it replaces an existing one. The body is the whole row, so an optional field that is left out is cleared. This covers beans and roasters now, and is the pattern for later resources. `POST` stays for ids the server makes, such as tokens.

The reason is retries. When a response is lost, sending the same request again must be safe, and with `POST` the second one is a 409 that the app cannot tell apart from a real conflict. The offline queue in the `sync` spec needs the same property. The app creates nothing yet, so this is the cheapest moment to change it.

Permissions depend on whether the row exists:

| Row | Shared (bean, roaster) | Personal (none yet) |
| --- | --- | --- |
| New | any logged-in user | any logged-in user |
| Exists, own | replaced | replaced |
| Exists, someone else's | 403, unless admin | 404, also for an admin |
| Deleted | 404 | 404 |

A deleted row is not revived, so a late retry cannot undo a delete.

To stay correct when two requests race, the write first inserts with `ON CONFLICT (id) DO NOTHING`. When nothing was inserted, it locks the row, checks the permission and updates, in the same transaction. Checking for the row first would leave a gap in which both requests try to insert.

*Alternatives:* `POST` that returns the existing row when the id repeats, which hides whether the new values were stored. A new id per attempt, which creates duplicates.

## Risks / Trade-offs

- [A delayed `PUT` can overwrite a newer edit] → Unlikely with one phone and no offline queue. Last-write-wins on `updated_at`, from the `sync` spec, settles it when sync is built.
- [A `PUT` by hand that leaves out a field clears it] → Documented on the endpoint. It already works this way when editing a bean.
- [A mistyped id creates a row instead of failing] → Accepted; only requests made by hand can do this.

## Migration Plan

Nothing to migrate. App 0.2.0 only reads beans and roasters, so it keeps working with the new API.
