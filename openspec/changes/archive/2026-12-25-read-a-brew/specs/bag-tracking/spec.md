## MODIFIED Requirements

### Requirement: Choosing the bean for a bag
"Add bag" on Home and My bags SHALL ask which bean it is, with only the beans of the catalog, a search and on Android the scan of a barcode. Choosing one SHALL open the form for a bag of it. A bean that is not there SHALL be possible to add, after which the form for its bag opens. When nothing matches the search, the new bean SHALL start with that name.

#### Scenario: Known bean
- **WHEN** the user adds a bag and chooses a bean
- **THEN** the form for a new bag of that bean opens, and going back leads to the choice

#### Scenario: New bean
- **WHEN** nothing matches the search and the user adds a new bean
- **THEN** the bean has the name that was searched for, and the form for a bag of it opens once it is saved

#### Scenario: Scan
- **WHEN** the user scans the barcode of one known bean
- **THEN** the form for a bag of that bean opens
