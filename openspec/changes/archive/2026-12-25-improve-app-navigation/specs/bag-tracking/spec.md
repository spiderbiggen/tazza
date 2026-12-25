## MODIFIED Requirements

### Requirement: Open bags
The app SHALL list the user's bags that are not finished, in the order the API returns them, each with the bean's name, origin and roast level, the grams left and the rest status. It SHALL leave out what is not known. Without open bags it SHALL say so and offer to add one.

#### Scenario: Bag with every fact
- **WHEN** a 250 g bag of a Colombian bean was roasted 10 days ago and 36 g of it was brewed
- **THEN** its row shows the bean, "Colombia", the roast meter, "214 g left" and "In peak window"

#### Scenario: Bag with only a bean
- **WHEN** a bag has no roast date and no weight
- **THEN** its row shows the bean without grams left or status

#### Scenario: No open bags
- **WHEN** the user has no open bags
- **THEN** the screen says so and offers to add one

#### Scenario: After a brew
- **WHEN** the user logs a brew of 18 g from a bag and returns to the list
- **THEN** the bag has 18 g less

## ADDED Requirements

### Requirement: Choosing the bean for a bag
"Add bag" on Home and My bags SHALL ask which bean it is, with only the beans of the catalog, a search and on Android the scan of a barcode. Choosing one SHALL open the form for a bag of it. A bean that is not there SHALL be possible to add, after which the form for its bag opens.

#### Scenario: Known bean
- **WHEN** the user adds a bag and chooses a bean
- **THEN** the form for a new bag of that bean opens, and going back leads to the choice

#### Scenario: New bean
- **WHEN** nothing matches the search and the user adds a new bean
- **THEN** the form for a bag of it opens once the bean is saved

#### Scenario: Scan
- **WHEN** the user scans the barcode of one known bean
- **THEN** the form for a bag of that bean opens
