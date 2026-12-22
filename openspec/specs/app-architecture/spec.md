# app-architecture Specification

## Purpose

How the app is split into Gradle modules and which way their dependencies point.

## Requirements

### Requirement: Layered app modules
The app SHALL be split into the Gradle modules `domain`, `data`, `design` and `presentation`, with `androidApp` and `adminWeb` as thin entry points. `domain` SHALL be plain Kotlin with no project dependencies, and `data` SHALL depend only on `domain`.

#### Scenario: Data depends inward only
- **WHEN** the `data` module is built
- **THEN** it compiles with only `domain` on its classpath from this project

### Requirement: Presentation and design stay independent of data
`design` SHALL NOT depend on `domain`, `data` or `presentation`. `presentation` SHALL depend on `design` and `domain`, SHALL NOT depend on `data`, and SHALL map domain values to design types where a component needs them. The entry points SHALL depend on both `presentation` and `data` and bind them together.

#### Scenario: Presentation cannot reach data
- **WHEN** a screen needs bean data
- **THEN** it reads it through an interface from `domain`, and the implementation from `data` is supplied by the entry point

#### Scenario: Design stays independent
- **WHEN** the design module is built
- **THEN** it compiles without `domain`, `data` or `presentation` on its classpath

#### Scenario: Roast level reaches a component
- **WHEN** a screen shows a bean's roast
- **THEN** presentation maps the `RoastLevel` to a design `RoastShade` and passes that to the component

### Requirement: Logic on personal data runs in the app
What is derived from the user's own data, such as a grind suggestion, SHALL be computed in the app's `domain` module from data the repositories provide, without a request of its own. The API SHALL store, validate and sync that data and SHALL NOT offer endpoints for such derived values. Catalog lookups, imports, image processing and exports stay on the server.

#### Scenario: Grind suggestion
- **WHEN** the brews, grinders and methods are available to the app
- **THEN** it works out the suggestion without asking the server for one
