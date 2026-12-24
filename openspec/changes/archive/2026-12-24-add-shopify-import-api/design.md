# Design

## Context

See `proposal.md` for motivation. The two steps and importing on the server only were decided in the design document.

## Decisions

### Only public addresses

The server usually runs in a home network, so an address that a user enters must not lead to something in there. Requests go to a host name over HTTPS on the usual port. The names are resolved by a resolver that drops every address that is not public, and the connection uses what it returned, so a name cannot resolve to something else in between. Redirects follow the same rules. What is read is limited in size and time.

### The preview is kept in memory

Each user has at most one, for an hour. *Alternative:* a table, which survives a restart, but needs cleaning up and contradicts "a preview saves nothing". After a restart the user reads the shop again.

### The preview has the ids of the beans

A bean gets its id in the preview. Committing twice, for example because the first response was lost, then adds nothing twice.

### What is read from a product

Labelled lines in the description ("Process: Washed") come first, then tags, then the title. A value that is not recognised is left out, because an empty field is easier to correct than a wrong one. Products that do not look like coffee are listed as such and not dropped.

### A photo that fails does not stop the import

The bean is saved without one, and a photo can be added later.

## Risks / Trade-offs

- [Shops can refuse or limit automated requests, as some of the shops tried while making this did] → The response says that the shop refused. The server says what it is and does not pose as a browser.
- [A shop with more than 250 products is not read as a whole] → The preview says so, and the address of one collection can be entered.
