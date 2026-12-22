# Design

## Context

See `proposal.md` for motivation. What shapes the approach:

- `BeanRepository`, `RoasterRepository` and `FlavorTagRepository` exist and return `Either<DomainError, T>`. A `Bean` holds a `RoasterId` and flavour tag slugs, not names.
- `presentation` has `App()`, one mapping and no navigation, view models, Koin or string resources. It targets Android and Wasm, and both entry points render the same `App()`.
- `presentation` may not depend on `data`, and `design` may not depend on any project module.
- The published design draws the catalog list, but not bean detail. It mentions "catalog and bean detail" side by side on expanded windows.

## Goals / Non-Goals

**Goals:** a pattern for later screens, and navigation that can grow into list and detail side by side without a rewrite.

**Non-Goals:** a general caching or refresh mechanism, and a shared scaffold for the future tabs.

## Decisions

### Navigation 3

Use the multiplatform Navigation 3 artifacts (`org.jetbrains.androidx.navigation3`, 1.2.0 stable when this was written). The back stack is a list the app owns, with one serializable key per screen: `BeanListKey` and `BeanDetailKey(id: String)`. Scenes give a later route to the two-pane layout from `design/README.md`.

Keys are registered in an explicit `SerializersModule`, because Wasm has no reflection to find them. Each entry gets its own saved state and view model store through the entry decorators, so a detail view model ends when its screen is popped.

*Alternative:* Navigation Compose is older and better documented, but the two-pane layout would have to be built by hand.

The first task proves the libraries build and run on both targets. If they do not, stop and revisit this decision before building screens.

### Combining data in use cases

Add two use cases in `domain/usecases`, each a `fun interface` with a `suspend operator fun invoke`:

- `GetBeans` loads beans and roasters concurrently and returns the beans with their roaster's name.
- `GetBeanDetail(id)` loads the bean first, then its roaster (when it has one) and the flavour tags concurrently.

A failure to load the beans is returned. A failure to load names is not, and the name is null or the tags are empty. The results are small domain types holding the `Bean` and the resolved names, so `Bean` itself does not change.

*Alternatives:* joining in the view models would repeat the logic. Embedding the roaster in the API's bean would save requests, but it changes the contract for something one extra call solves.

### One view model per screen

Each exposes a `StateFlow` of a sealed UI state: `Loading`, `Content` and `Error`. `Content` for the list may be empty. Lists in the state are immutable collections. Screens are split into a stateful part that collects the view model and a stateless part with state in and callbacks out, which tests and previews use.

Data loads once when the view model is created, and again on retry. The convention in `app/AGENTS.md` of sharing with `WhileSubscribed(500)` is for upstream flows. Here it would reload the list on every return from a detail screen.

The detail screen receives only the bean id and fetches the bean. That costs a request the list could have saved, but it also works after process death.

### Errors

Presentation maps `DomainError` to a message kind, and the screen maps that to a string:

| Error | Message | Action |
| --- | --- | --- |
| `Unavailable` | Can't reach the server | Retry |
| `NotFound` on detail | This bean no longer exists | Go back |
| Anything else | Something went wrong | Retry |

`DomainError.Unexpected` is documented as not worth retrying. It still gets a retry here on purpose, because the list is the start screen and would otherwise be a dead end.

Causes never reach the UI state.

### Layout

List, following the catalog mockup's bean rows: title "Beans"; rows with name, "roaster · origin", notes and roast meter, separated by dividers. The mockup has no thumbnail here, so neither does the list. The whole row opens the detail screen. The mockup's "Add bag" button waits for bags.

Detail, based on the top of the mockup's bag detail:

```
+--------------------------------+
| <-  KILN & CO                  |  roaster in the app bar
| +------+  Pink Bourbon         |  72 dp thumbnail, headline
| | bean |  Colombia             |  origin or "Blend"
| +------+  ##... Medium-light   |  meter and its label
| [Red apple] [Caramel]          |  tasting notes as static tags
| Process          Washed        |
| Variety          Pink Bourbon  |
| Flavour          Fruity, Sweet |
+--------------------------------+
```

Process, variety and flavour are labelled rows rather than unlabelled chips as in the mockup: "Pink Bourbon" is both a name and a variety, so a bare chip is ambiguous. On wide windows both screens keep this layout at a limited content width.

### Design module

- `BeanThumb` takes a nullable `RoastShade`. Null uses a neutral tint from the surface and `onSurfaceVariant` colours.
- A new `TazzaTag` is the mockup's static chip: 8 dp shape, `surfaceContainerHighest`, `onSurfaceVariant` text, no click handling.

### Wiring and strings

`presentation` exposes a `presentationModule` with the use cases and view models, in the plain Koin DSL. Both entry points load it next to `dataModule`. User-facing text goes in Compose string resources, in English only.

### Tests

Use cases and view models are tested in `commonTest` with fake repositories. Stateless screens are tested on nodes and callbacks, as `app/AGENTS.md` asks, as Android host tests. That needs Compose UI test support and Robolectric, which the project does not have yet.

## Risks / Trade-offs

- [Navigation 3 is young, and stable 1.2.0 has not been built here for either target] → The first task checks it before any screen is written.
- [Browser back and forward may not follow the app's back stack on Wasm] → Record the behaviour in the first task. The on-screen back button must work; browser history support can be a later change. Checked with Navigation 3 1.2.0: the app adds no browser history entries, so browser back leaves the admin view from any screen. Forward and on-screen back work.
- [The admin view on localhost calls the API from another origin, and the server has no CORS setup] → Verify the data on Android. For Wasm, check that it builds, starts and shows the error state.
- [A new database has no beans] → Add a few through the API for manual testing. The empty state is specified.
- [Data gets stale, since nothing refreshes it] → Accepted for now; reopening the app reloads it. Sync will replace this.
