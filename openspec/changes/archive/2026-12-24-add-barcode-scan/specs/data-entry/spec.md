# Spec Delta

## ADDED Requirements

### Requirement: Scanned barcode of a bean
On Android the barcode field of the bean form SHALL offer to scan the barcode. After saving a new bean whose form was opened by scanning a bag, the app SHALL open the form for a bag of that bean, from which going back leads to the bean.

#### Scenario: Scan into the field
- **WHEN** the user scans a barcode from the field
- **THEN** the field has its digits, and the rest of the form is as it was

#### Scenario: New bean from a bag
- **WHEN** the user scans a bag that is not in the catalog, enters the name of the bean and saves
- **THEN** the bean is stored with the barcode, and the form for a bag of it opens
