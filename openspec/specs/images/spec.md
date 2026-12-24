# Images Specification

## Purpose
Bean and roaster photos with server-side variants.

## Requirements

### Requirement: Upload
`POST /api/v1/images` SHALL accept one multipart JPEG, PNG or WebP of at most 10 MiB, apply its EXIF orientation, drop all other metadata, and create WebP `thumb` (at most 256 px) and `full` (at most 1024 px) variants that keep transparency and are never enlarged. Originals SHALL NOT be kept. The type SHALL be taken from the content of the file, and anything else, such as SVG, is rejected.

#### Scenario: SVG rejected
- **WHEN** a client uploads an SVG
- **THEN** the system responds 415

#### Scenario: Photo of a phone
- **WHEN** a client uploads a JPEG that is stored sideways and has a location
- **THEN** both variants are upright and have no location

#### Scenario: Too large
- **WHEN** a client uploads more than 10 MiB
- **THEN** the system responds 413

#### Scenario: Broken or huge picture
- **WHEN** the file cannot be decoded, or would take more than 128 MiB decoded
- **THEN** the system responds 422 and stores nothing

### Requirement: Deduplication
Image metadata SHALL include the sha256 of the uploaded file, so identical files are stored once. Uploading a file that is there SHALL respond 200 with the existing image, and a new one 201.

#### Scenario: Same file twice
- **WHEN** the same bytes are uploaded twice
- **THEN** both responses have the same id, and one stored file is referenced

### Requirement: Serving
`GET /api/v1/images/{id}?size=thumb|full` SHALL be cacheable forever, and gives `full` without a size. Images that a bean or roaster refers to are readable without a token; others need one. `DELETE /api/v1/images/{id}` SHALL remove an image and its files by the rules for shared rows: for its creator or an admin, and only when nothing references it.

#### Scenario: Referenced image
- **WHEN** a client deletes an image still used by a bean
- **THEN** the system responds 409

#### Scenario: Unused image
- **WHEN** a user deletes an image they uploaded that nothing refers to
- **THEN** the system responds 204, and the image is not found afterwards

#### Scenario: Photo of a bean
- **WHEN** a client without a token requests the image of a bean
- **THEN** the system returns it, and shared caches may keep it

#### Scenario: Image that nothing refers to
- **WHEN** a client without a token requests an image that was only uploaded
- **THEN** the system responds 401

### Requirement: Storage abstraction
Files SHALL live on local disk behind a storage trait so S3-compatible storage can replace it.

#### Scenario: Swap backend
- **WHEN** another storage implementation is configured
- **THEN** no API or schema change is needed
