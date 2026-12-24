# Spec Delta

## MODIFIED Requirements

### Requirement: Search
The catalog SHALL be narrowed while the user types to the rows that contain every word of the search, regardless of case. A bean SHALL be found by its name, roaster, origin, process, variety and tasting notes, a roaster by its name and country, and a grinder or brewer by its brand, model and other names.

#### Scenario: Words from different fields
- **WHEN** the user searches for the name of a roaster and a tasting note
- **THEN** the beans of that roaster with that note are shown

#### Scenario: Other name of a grinder
- **WHEN** the user searches for the name a grinder is sold under elsewhere
- **THEN** the grinder is shown

#### Scenario: Nothing found
- **WHEN** nothing contains the search
- **THEN** the screen says so and offers to add something to the catalog
