# Design

## Decisions

### A photo that waits has an id of its own

The server makes the ids of photos, so the device gives a waiting one an id that the server never makes (`waiting-` and a UUID). The form and the edit use it like any other. Just before the edit is sent, the photo is uploaded and its id takes the place of that one. The device remembers which id it got, because a form that is still open may send the old one.

The files are kept next to the database, not in it: SQLite on Android cannot read a row of more than about 2 MB.

When the server cannot use the file, the bean is sent without a photo and that counts as refused. A file whose form was never saved is deleted after a week, when another photo is added and no edit waits.

### WorkManager sends in the background

It keeps the task when the app or the device stops, waits for a network and tries again with longer pauses while the server is unreachable. A network does not mean that the server at home is reachable, so trying again is needed.

A new edit replaces the task, which also tries at once. A task that is stopped halfway may send an edit twice. That is safe: it replaces a row with the same content and time.

### A notice above the navigation bar

It is on the main screens only, so it is not in the way of a form. The number of refused edits stays until the user closes it, because their edit is gone from the screen.

A photo that is replaced while the server is unreachable stays on the server. It is not worth a second kind of waiting work.
