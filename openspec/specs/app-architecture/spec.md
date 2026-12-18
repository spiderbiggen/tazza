# app-architecture Specification

## Purpose

How the app is split into Gradle modules and which way their dependencies point.

## Requirements

### Requirement: Layered app modules
The app SHALL be split into the Gradle modules `domain`, `data`, `design` and `presentation`, with `androidApp` and `adminWeb` as thin entry points. `domain` SHALL be plain Kotlin with no project dependencies, and `data` SHALL depend only on `domain`.

Status: partial. The module boundaries exist; `data` holds the generated API client and the catalog repositories, which no entry point uses yet.

#### Scenario: Data depends inward only
- **WHEN** the `data` module is built
- **THEN** it compiles with only `domain` on its classpath from this project

### Requirement: Presentation and design stay independent of data
`design` SHALL NOT depend on `domain`, `data` or `presentation`. `presentation` SHALL depend on `design` and `domain`, SHALL NOT depend on `data`, and SHALL map domain values to design types where a component needs them. The entry points SHALL depend on both `presentation` and `data` and bind them together.

Status: partial. The entry points start Koin with the data layer, but no screen reads from it yet.

#### Scenario: Presentation cannot reach data
- **WHEN** a screen needs bean data
- **THEN** it reads it through an interface from `domain`, and the implementation from `data` is supplied by the entry point

#### Scenario: Design stays independent
- **WHEN** the design module is built
- **THEN** it compiles without `domain`, `data` or `presentation` on its classpath

#### Scenario: Roast level reaches a component
- **WHEN** a screen shows a bean's roast
- **THEN** presentation maps the `RoastLevel` to a design `RoastShade` and passes that to the component
