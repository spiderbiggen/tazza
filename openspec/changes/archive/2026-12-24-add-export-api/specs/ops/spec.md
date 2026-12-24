# Spec Delta

## MODIFIED Requirements

### Requirement: Export
`GET /v1/export` SHALL return all of a user's data as one JSON document, with the shared rows it refers to, and `GET /v1/export/brews.csv` the brew log as CSV, with names instead of ids. `GET /v1/export/images.zip` SHALL return the photos that the user uploaded or that the exported beans and roasters show, named by id. All need a login. A text in the CSV that a spreadsheet would run as a formula MUST be made harmless.

#### Scenario: CSV export
- **WHEN** a user requests the CSV
- **THEN** every non-deleted brew is included

#### Scenario: Deleted grinder
- **WHEN** a brew was made with a grinder that the user deleted since
- **THEN** the CSV still has the name of the grinder

#### Scenario: Formula in a shared name
- **WHEN** a bean is named `=1+1`
- **THEN** a spreadsheet shows that text and does not calculate it

#### Scenario: Someone else's data
- **WHEN** a user requests an export
- **THEN** it has no bags, brews, gear, recipes or methods of other users, except shared recipes they brewed with
