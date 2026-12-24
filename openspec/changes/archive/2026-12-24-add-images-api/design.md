# Design

## Context

See `proposal.md` for motivation. The container has no system packages, so everything has to be linked statically.

## Decisions

### WebP through libwebp

The pure Rust encoder only writes lossless WebP, which makes a photo about ten times as large. `libwebp` is C, but is compiled into the binary, as the crypto library already is. Decoding is done in Rust, because that is where hostile files arrive.

### The server makes the id

An upload is a `POST`, and its answer has the id. Sending the same file again gives the photo that is there, found by the hash of the uploaded bytes, so an upload whose response was lost can be repeated.

### Public while something public uses it

A photo is public when a bean or roaster refers to it. That is looked up when it is served. *Alternative:* a flag that is set when a photo is attached. It would have to be kept right in every place that changes a bean or roaster.

### Deleting follows the rules of the catalog

A photo has a creator, like other shared rows, and goes by the same rules: the creator or an admin may delete it, and only when nothing refers to it. The files go after the row, so a failure leaves a file that nobody can reach instead of a photo without a file.

### Limits

An upload is at most 10 MiB, a decoded photo at most 128 MiB (about 44 megapixels), and two are processed at a time. A small file can hold a very large picture, so the size is checked before it is decoded.

### Orientation is applied, the rest of the metadata is dropped

A phone stores photos sideways with a note on how to turn them. The photo is turned before that note is dropped.

## Risks / Trade-offs

- [A photo with a wide colour profile looks slightly duller, because the profile is dropped too] → Accepted for photos of coffee bags.
- [Photos that were uploaded and never attached stay] → The app deletes a photo that it replaces. An admin can delete others.
