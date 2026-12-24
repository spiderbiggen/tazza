# Design

## Decisions

### The JSON has the rows of a first sync

A sync without a cursor already returns every row of the user with the shared rows that they refer to, from one snapshot. The export has the same lists, so a new table that syncs is exported too.

### The CSV has names

Someone who opens it in a spreadsheet has nothing to look ids up with. Names come from the database, also those of deleted gear, because its brews stay. Times are in UTC, since the server does not know where a brew was made.

Shared names were typed by other users, and a spreadsheet runs a cell that starts with `=`, `+`, `-` or `@` as a formula. Such a text gets an apostrophe in front, which spreadsheets do not show. The file starts with a byte order mark, without which Excel misreads letters such as é.

### The zip is sent while it is made

All photos together may be larger than the memory of a home server, and the container cannot write a temporary file. Photos are already compressed, so the zip does not compress them again. It has the full size of the photos that the user uploaded and of those on beans and roasters in their export, named by id, as in the JSON.

A photo whose file is missing is left out and logged: the others are worth having.
