# Proposal

## Why

The admin view is mostly used on a PC, but it is as large and as narrow as on a phone. The text is small and most of the window stays empty.

## What Changes

- In a window of 840 dp or wider, everything in the admin view is a quarter larger.
- The catalog of the admin view uses more of the width, with its rows in columns. Forms and the login keep a width that is easy to read.
- A form does not open next to the catalog: choosing another row would then lose what was typed.

## Capabilities

### Modified Capabilities

- `admin-view`: how it uses a wide window.

## Impact

- The admin view only. The app stays as it is.
