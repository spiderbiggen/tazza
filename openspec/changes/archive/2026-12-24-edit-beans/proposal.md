# Proposal

## Why

A mistake in a bean, such as a wrong roaster or process, can only be corrected with the API, and a bean that was added twice can only be removed there.

## What Changes

- The bean detail offers to edit the bean to whoever added it, and to admins, and shows the new values afterwards.
- The form for a new bean also corrects and deletes an existing one.
- The form has a field for the barcode.

### Out of scope

- Scanning the barcode, and photos.

## Capabilities

### Modified Capabilities

- `catalog-editing`: correcting and deleting beans.
- `data-entry`: a barcode for a new bean.
- `bean-browsing`: the detail offers to edit, and follows changes.

## Impact

- App only: the bean form and detail in `presentation`, and deleting a bean in `domain` and `data`.
