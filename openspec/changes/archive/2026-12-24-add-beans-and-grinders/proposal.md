# Proposal

## Why

A new bag of coffee can only be added with requests by hand, and so can a grinder. Until both exist, the app cannot log an espresso, and its log form tells a new user to add a grinder without offering a way to do it.

## What Changes

- Add a form for a new bean, opened from the bean list. After saving, the new bean is shown.
- Choose the bean's roaster in that form, or add a new one by name.
- Add a form for a grinder the user owns, opened from the log form. After saving, that grinder is selected there.
- Ask for a login first when the user is logged out, as for logging a brew.
- Show a new bean in the list without restarting the app.

### Out of scope

- Editing beans, roasters and grinders, including recording a calibration. This is the intended next change.
- Deleting any of them.
- Adding offline. The app needs the server to save, as for a brew.
- Photos, and barcodes, typed or scanned.
- Adding grinder models. The user chooses from those the API ships with.
- Brewers, bags, the mockup's "Add to catalog" chooser, and separate screens for roasters or gear.
- A roaster's country and website.

## Capabilities

### New Capabilities

- `data-entry`: how the user adds beans, their roasters and own grinders in the app.

### Modified Capabilities

- `bean-browsing`: the list offers to add a bean, and shows a new one after it is saved.
- `brew-logging`: the log form offers to add a grinder, and selects it afterwards.
- `app-login`: adding a bean asks for a login and continues after it.

## Impact

- App: `domain` (models, repository interfaces), `data` (repositories, mapping), `presentation` (two forms, bean list, log form, navigation), and `design` where a component is missing.
- Docs: `README.md`, where adding by hand is then only needed for what the app cannot do.
- No API or database changes; the endpoints exist.
