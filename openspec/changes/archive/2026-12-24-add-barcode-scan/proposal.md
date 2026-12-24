# Proposal

## Why

A bag in the hand is found fastest by its barcode. Beans have a barcode, but it can only be typed, and the catalog does not search it.

## What Changes

- A scan button in the search of the catalog finds the bean of a bag and opens the form to add that bag.
- A barcode that is not in the catalog opens the form for a new bean with the barcode filled in, followed by the form for the bag.
- A scan button in the barcode field of the bean form.
- The search of the catalog finds barcodes too.

### Out of scope

- Scanning in the web view, where the buttons are left out.

## Capabilities

### Modified Capabilities

- `catalog-browsing`: scanning a bag, and searching for a barcode.
- `data-entry`: a bean for an unknown barcode, and scanning into the field.

## Impact

- New dependency on Android: the code scanner of Google Play services. It needs no camera permission. A phone without Play services cannot scan, and the app says so.
