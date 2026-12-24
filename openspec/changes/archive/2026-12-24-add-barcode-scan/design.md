# Design

## Context

See `proposal.md` for motivation. Many specialty bags have no barcode, so scanning is a shortcut and never required.

## Decisions

### The scanner of Google Play services

It shows its own screen and hands back only the code, so the app needs no camera permission and no camera code. The mockup draws a scanner of our own. *Alternative:* CameraX with the bundled ML Kit, which looks like the mockup and works without Play services, but adds several megabytes and a permission. A camera permission would also have to be granted before the camera app can take a photo of a bag.

### Looking the code up on the phone

The catalog is loaded as a whole, so the lookup needs no request and will work offline.

### Leading zeros do not count

The same product can be stored with 12 digits (UPC-A) or with 13 that start with a zero (EAN-13), depending on who typed or scanned it.

### Several beans with one barcode

The code goes into the search, which shows those beans. That needs no screen of its own, and the user sees how to get back to everything.

## Risks / Trade-offs

- [Play services downloads the scanner when it is first used, which fails without a connection] → The app asks for it at installation, and shows a message when it cannot start.
- [Closing the scanner is reported as a failure with its own code, not as a cancelled task] → That code is mapped to a cancelled scan.
