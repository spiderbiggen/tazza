# Design

## Decisions

### Kept in memory

There is one server, so the counts need no database. A restart forgets them, which gives an attacker at most ten more attempts.

One moment is kept per address: when all of its attempts are paid off. An address is forgotten once that has passed, so the list stays as small as the number of recent clients. An IPv6 client can use a whole /64 network, so that counts as one address.

### The address of the client

Behind a proxy, every connection comes from the proxy. `TAZZA_CLIENT_IP_HEADER` names the header with the real address, `CF-Connecting-IP` for Cloudflare. It is off by default, because without such a proxy anyone could send the header and get a new limit with each request.

When it is not set behind a proxy, all clients share one limit. That is strict and annoying, but not unsafe.
