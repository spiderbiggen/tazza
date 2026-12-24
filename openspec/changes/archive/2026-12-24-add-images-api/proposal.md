# Proposal

## Why

Beans and roasters have no pictures, while a bag is easiest to recognise by its photo.

## What Changes

- `POST /v1/images` takes a photo, and stores two WebP sizes of it without its metadata.
- `GET /v1/images/{id}` serves them, and `DELETE /v1/images/{id}` removes a photo that nothing uses.
- A bean can refer to a photo with `image_id`, and a roaster with `logo_image_id`.

### Out of scope

- Photos in the app: the next change.
- SVG, JPEG XL and removing the background, which the design leaves for later.
- Another storage than the local disk.

## Capabilities

### Modified Capabilities

- `images`: uploading, serving and deleting are built.
- `catalog`: photos of beans and roasters.

## Impact

- API: a new table, two columns and a folder for the files, `TAZZA_IMAGES_DIR`. A container needs a volume for it, or photos are lost when it is replaced.
- A client that replaces a bean or roaster and leaves out the photo takes it off, as with every other field.
