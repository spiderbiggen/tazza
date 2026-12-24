# Design

## Decisions

### Two times for each row

`updated_at` is when the user made the edit, and decides which edit wins. `changed_at` is when the server stored it, and decides what a device has not seen yet. With one time, either an edit that is uploaded late would be missed by the other devices, or it would beat a later edit.

### The rule is in a trigger

There are more than twenty write statements. A trigger on each table applies the rule to all of them, also to those that are added later. The transaction carries the time of the edit in a setting. A refused edit fails the transaction, so the flavour tags of a bean or the ranges of a recipe are not replaced either.

### A refused edit is a 409

The app then drops its edit and takes the stored row. Answering 200 with the stored row would hide that nothing was saved.

Sending the same edit twice is accepted, because a response can get lost. A time in the future counts as now, so a device whose clock is ahead cannot block later edits for long.

### A deletion is final

An edit of a deleted row stays a 404, also when the edit is later. Bringing a row back would surprise more than it helps.

### One time for a grinder and its references

They are one unit in the app, and the references have no times of their own. Editing both on two devices at once keeps the later of the two.

### The cursor is one minute early

A row gets its time when its transaction starts and becomes visible when it ends, so a row could appear with a time before the cursor. The cursor is therefore a minute in the past. The rows of that minute are sent twice, which does no harm: they replace themselves.

A number from the database's transaction counter would be exact, but starts again when a backup is restored on a new server.

### Deleted shared rows are not listed

A shared row that is in use cannot be deleted, so the user's rows never refer to one.
