# Design

## Context

See `proposal.md` for motivation. What shapes the approach:

- `AuthRepository` has `isLoggedIn`, `login` and `logout`, but no screen uses it. The bean screens work without a login and must keep doing so.
- `PUT /v1/brews/{id}` creates or replaces a brew, so it can be repeated safely.
- `App()` is shared by Android and the admin view, so both get the new screens.
- The app keeps no local data except the token.

## Goals / Non-Goals

**Goals:** a form where logging a repeat brew takes a few taps.

**Non-Goals:** a form that adapts to every method, and any local cache.

## Decisions

### Login only when needed

The bean screens stay public. "Log brew" checks `isLoggedIn` and opens the login screen first when needed, then continues to the form. A stored token can also be revoked on the server, which shows up as a 401. The form then keeps its values and offers to log in, with the login screen on top of it in the back stack. The message stays until a login succeeds, so going back from the login changes nothing.

The device name comes from the entry point: the device model on Android, "Admin view" on Wasm.

### One form, for espresso

```
+----------------------------------+
| <-  Log espresso                 |
| Le Comte                         |
| Grinder   Sage the Smart Gri...  |  a choice only with several grinders
| Grind     ( - )   14   ( + )     |  two steppers for coarse_fine
| Dose      [ 18.0 ] g             |
| Yield     [ 36.0 ] g       1:2.0 |
| Time      [ 28   ] s             |
| ( Sour )  ( Balanced ) ( Bitter )|
| Score     * * * * *              |
| Taste tags, Notes                |
|                         [ Save ] |
+----------------------------------+
```

Grind and dose start at the values of the user's latest espresso with this bean and grinder, taken from the history the detail screen also uses. The grind is left empty when that brew predates `calibrated_at`, because the number no longer means the same. `-` and `+` need a value to step from, so the number can also be typed.

The form's values live in saved state, so they survive rotation and process death. Each text field has a `TextFieldState` in the view model, which copies what is typed into the form. A field then never waits for the view model to show a key, and the form stays one immutable value to validate, store and save. *Alternative:* a form per method category. It has no user yet, and the API already stores what it would need.

### Saving once

The form creates the brew's id and `brewed_at` on the first attempt and reuses both on every retry. If the first attempt did arrive, the retry replaces it, so there is one brew with the values the user sees.

### History on the bean screen

Brews load separately from the bean, so a failure there leaves the bean visible. The section reloads when the screen is shown again after saving, because the load hangs on the start of collecting its state. This is a deliberate exception to the load-once rule in `app/AGENTS.md`, and it only affects the section, not the whole screen.

## Risks / Trade-offs

- [A failed save loses the brew if the app is closed for good] → Accepted while logging is online-only. The form survives process death, and offline logging solves the rest.
- [A mistyped brew cannot be corrected in the app] → It can be replaced through the API. An edit screen is the likely next change after this one.
- [Without a logout button, a login can only be ended by revoking the token or clearing the app's data] → Accepted for a personal app.
