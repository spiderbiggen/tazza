# Design

## Context

See `proposal.md` for motivation. What shapes the approach:

- `PUT` on beans, roasters and own grinders creates or replaces the row with a client-made id, so it can be repeated safely. The app's repositories for them only read.
- The log form already keeps its values in saved state as one JSON string, with a `TextFieldState` per field and an id that is reused on every attempt.
- `BeanListViewModel` loads once, when created. `LogBrewViewModel.load()` does nothing once its content is there. Neither would notice a new row.
- `LoginKey` can only continue to a log form.
- The API ships with one grinder model, the Sage the Smart Grinder Pro.

## Goals / Non-Goals

**Goals:** forms the editing change can reuse, and the same save behaviour as the log form.

**Non-Goals:** a shared form framework, and any local cache.

## Decisions

### Flow

```
 bean list --[+]--> [login] --> new bean --save--> bean detail
                                                       |
                                                    log form --[add grinder]--> new grinder
                                                       ^                             |
                                                       +------------- save ----------+
```

The plus opens the bean form directly. *Alternative:* the mockup's chooser. With one thing to add from the list it is only an extra tap. After saving, the bean's detail replaces the form in the back stack.

The grinder form opens from the log form, because that is where a missing grinder is noticed. *Alternative:* a gear screen. It has little to show until brewers and editing exist.

### Whole rows in the repositories

`saveBean(Bean)`, `saveRoaster(Roaster)` and `saveGrinder(UserGrinder)` take the domain type that reading returns, like `saveBrew`. PUT clears what is left out, so a whole row is the safe shape for editing later. `UserGrinder` gains `notes`, and `GrinderModel` gains `aliases`; both are in the API but dropped by the mapping today.

### Two requests for a bean with a new roaster

Saving stores the roaster first and then the bean, because the bean refers to it. The ids of both are made on the first attempt and kept in the form's saved state, so a retry repeats both requests with the same ids. This lives in a use case, not the view model. *Alternative:* an endpoint that stores both at once. It would save one request and add an API contract for a case that repeating already covers.

A new roaster takes an explicit tap on "Add 'X'". *Alternative:* treat any unmatched text as a new roaster. That is a tap less, but every typo would land in the shared catalog, where the app cannot correct it yet.

### Free text for origin, process and variety

The API stores them as free text, so the form has plain text fields, trimmed, with blank meaning not set. *Alternative:* the mockup's fixed choices with "Other". That needs lists nobody maintains yet, and the origin reference in `catalog` is the planned answer for origins.

### The list refreshes on a signal

`BeanRepository` exposes a flow that emits after a bean is saved, like `AuthRepository.logins`. The list view model reloads on it and keeps its content on screen. It remembers a failed reload and repeats it when the screen is next collected. *Alternative:* reload on every return. That costs a request each time and goes against the load-once rule.

### The log form knows the new grinder's id

The log form makes the id of the grinder, keeps it in its own saved state and passes it in the navigation key of the grinder form. When the log form is shown again it reloads its start, and selects the grinder if one with that id is now there. This needs no result passing, and it still works when the system ended the app while the grinder form was open, when the log form's view model does not exist. *Alternative:* a signal as for beans, which would be missed in exactly that case.

Selecting uses the existing `withGrinder`, so a dose the user typed is kept. During the reload the form stays visible. If the id is not in the list, the user went back without saving and nothing changes. The stored id is dropped once the form knows whether the grinder is there. The form's state is shared without a stop timeout, because a quick return within it would skip the reload.

### Login destination

`LoginKey` gets a destination (none, log a brew of a bean, or add a bean) in place of `logBrewOf`. It stays serializable and registered in `navConfiguration`, together with the two new keys.

## Risks / Trade-offs

- [A typo in a bean cannot be corrected in the app] → It can be replaced through the API, as `README.md` describes. Editing is the next change.
- [With one grinder model, someone with another grinder still cannot add theirs] → Accepted here: a model needs a checked range and step, and is added with a migration. The form works with any number.
- [A roaster can be left without a bean, when it was stored, the bean failed and the user gives up] → Harmless, and it is suggested the next time.
- [Two people can add the same roaster or bean at the same time] → Accepted for a personal app. Suggestions catch the common case.
- [Free text gives "Ethiopia" and "ethiopia" as different origins, and the API's filters match exactly] → The app has no filters yet; whoever adds them has to deal with it.
- [A grinder's model cannot change once stored, so when the response to a save was lost, trying again with another model keeps failing with a general message] → Going back selects the stored grinder. It needs a second model to happen at all.
- [A form is lost if the app is closed for good before saving] → Accepted while saving is online-only, as for a brew.
