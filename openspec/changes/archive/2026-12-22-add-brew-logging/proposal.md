# Proposal

## Why

Brews can be stored since `add-brew-api`, but only with requests by hand. Logging has to be possible from the phone next to the machine, or it will not be done.

## What Changes

- Add a login screen. Brews are personal, and the app can log in but has no screen for it. Browsing beans stays public.
- Add an espresso log form, opened from a bean. It starts with the grind setting and dose of the last espresso with that bean and grinder.
- Show the user's brews of a bean on its detail screen.

### Out of scope

- Logging offline. The app needs the server to save a brew.
- Logging other methods than espresso.
- Editing or deleting a brew.
- Screens to add or edit beans and grinders. Both are added through the API for now.
- Bags, brewers, recipes, recommendations and nudges.
- A logout button and a brew timer.

## Capabilities

### New Capabilities

- `app-login`: when the app asks for a login and how the login screen behaves.
- `brew-logging`: the app's espresso log form and the brew history of a bean.

### Modified Capabilities

- `bean-browsing`: the detail screen also leads to logging a brew.
- `gear`: the app shows grind settings, so grinder units are fully built.

## Impact

- Depends on `add-brew-api`.
- App: `domain` (models, repositories, use cases), `data` (repositories), `presentation` (login, log form, bean detail, navigation), `design` where a component is missing, and a device name from both entry points.
- Docs: `README.md`, and `app/AGENTS.md` where a convention changes.
- No API or database changes.
