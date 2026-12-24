# Spec Delta

## ADDED Requirements

### Requirement: Scan a bag
On Android the search of the catalog SHALL offer to scan the barcode of a bag. When one bean has that barcode, the form to add a bag of it SHALL open. When several have it, the search SHALL show them. When none has it, the form for a new bean SHALL open with the barcode filled in. Leading zeros SHALL NOT count. The forms come after a login when the user is logged out.

#### Scenario: Known barcode
- **WHEN** the user scans a bag and one bean has its barcode
- **THEN** the form for a bag of that bean opens

#### Scenario: Several beans
- **WHEN** two beans have the scanned barcode
- **THEN** the catalog shows those two, each with the offer to add a bag

#### Scenario: Unknown barcode
- **WHEN** no bean has the scanned barcode
- **THEN** the form for a new bean opens with that barcode, and says that it is not in the catalog yet

#### Scenario: Scanner closed
- **WHEN** the user closes the scanner without scanning
- **THEN** the catalog is as it was

#### Scenario: Scanner cannot start
- **WHEN** the phone cannot start the scanner
- **THEN** the app says so and that the barcode can be typed instead

## MODIFIED Requirements

### Requirement: Search
The catalog SHALL be narrowed while the user types to the rows that contain every word of the search, regardless of case. A bean SHALL be found by its name, roaster, origin, process, variety, tasting notes and barcode, a roaster by its name and country, and a grinder or brewer by its brand, model and other names.

#### Scenario: Words from different fields
- **WHEN** the user searches for the name of a roaster and a tasting note
- **THEN** the beans of that roaster with that note are shown

#### Scenario: Other name of a grinder
- **WHEN** the user searches for the name a grinder is sold under elsewhere
- **THEN** the grinder is shown

#### Scenario: Nothing found
- **WHEN** nothing contains the search
- **THEN** the screen says so and offers to add something to the catalog
