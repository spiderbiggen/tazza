# Proposal

## Why

The API stores photos of beans and logos of roasters, but the app neither shows nor adds them. Correcting a bean in the app even takes its photo off.

## What Changes

- The forms for beans and roasters get a photo, from the camera or the gallery, that can be replaced and removed.
- The photo of a bean replaces the bean glyph wherever a bean has a thumbnail. The catalog shows thumbnails too, and the logos of roasters.
- Photos are cached on the phone.

### Out of scope

- Photos of grinders and brewers. A note in the mockups mentions them, but the data model has photos for beans and roasters only.
- Uploading while offline, which comes with the offline app.
- Cutting the bag out of its background, which the design leaves for later.

## Capabilities

### Modified Capabilities

- `catalog-editing`: the photo in the forms.
- `bean-browsing`: photos in lists and on the detail screen.
- `auth`: public photos and the upload limit are built, which the previous change left out of this spec.

## Impact

- New dependency: Coil, which loads and caches the photos with the app's own HTTP client.
- No new permission: the camera app of the phone takes the photo.
