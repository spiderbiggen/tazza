# Design

## The cookie

`__Host-tazza-session`, with `HttpOnly`, `Secure`, `SameSite=Strict` and `Path=/`. The `__Host-` prefix makes the browser refuse it from another host, also from a sibling on the same domain. Its value is an ordinary token, stored as a hash like the others, so revoking and roles work the same.

## Requests from other sites

`SameSite` looks at the site and not at the origin, so it lets through requests of other hosts on the same domain. Everything but `GET` and `HEAD` therefore also needs `Sec-Fetch-Site: same-origin`, which browsers set themselves and pages cannot. Browsers without that header (Safari before 16.4) cannot use the cookie for changes. The login needs it too, so another site cannot log someone in.

Rejected: a token against forgery in each form, which needs state and does no more here.

## When it ends

The end is stored with the token, so the server does not depend on the browser. `GET /api/v1/me` moves it forward and sends the cookie again: the admin view asks for that whenever it is loaded. Doing it on each request would write to the database all the time.

## Logging out

Only the server can remove the cookie. When it cannot be reached the login stays, and the page says so instead of pretending.
