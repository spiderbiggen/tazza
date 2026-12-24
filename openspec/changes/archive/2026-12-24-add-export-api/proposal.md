# Proposal

## Why

The brew log cannot be made again. A user must be able to keep a copy that does not depend on this server or app.

## What Changes

- `GET /v1/export` gives everything of the user, and the shared rows it refers to, as one JSON document.
- `GET /v1/export/brews.csv` gives the brew log for a spreadsheet, with names instead of ids.
- `GET /v1/export/images.zip` gives the photos.

### Out of scope

- Reading an export back in. The JSON has all fields that this needs.
- The screen for it in the app. It is the next change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `ops`: the export is built.

## Impact

- API: three routes. New dependencies: `csv`, and `zip` without compression.
