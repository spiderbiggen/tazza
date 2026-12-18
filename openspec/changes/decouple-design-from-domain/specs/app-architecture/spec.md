## MODIFIED Requirements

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
- **THEN** presentation maps the `RoastLevel` to a design `RoastTone` and passes that to the component
