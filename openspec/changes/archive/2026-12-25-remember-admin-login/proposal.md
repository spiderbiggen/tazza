# Proposal

## Why

The admin view keeps its token in memory, so each reload asks for the password again. Browser storage is no answer, because any script on the page can read it.

## What Changes

- The API can keep a login in a cookie that scripts cannot read, with `POST` and `DELETE /api/v1/auth/session`. Requests may carry that cookie instead of a bearer token.
- Such a login ends 30 days after the last visit. Logins of devices, with a bearer token, still do not end by themselves.
- A change that is made with the cookie only counts when the page of the same origin made it.
- The admin view logs in this way, and only asks for a login when there is none.

## Capabilities

### Modified Capabilities

- `auth`: logins of a browser.
- `admin-view`: a reload keeps the login.
- `app-api-client`: how the admin view logs in and out.

## Impact

- API: a migration that adds when a token ends, and two endpoints. App: the admin view only, Android stays as it is.
- The admin view and the API have to be on one origin, as they are now.
