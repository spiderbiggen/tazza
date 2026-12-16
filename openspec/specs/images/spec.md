# Images Specification

## Purpose
Bean and roaster photos with server-side variants.

## Requirements

### Requirement: Upload
`POST /v1/images` SHALL accept multipart JPEG, PNG or WebP, strip EXIF data, and create WebP `thumb` (256 px) and `full` (1024 px) variants. Originals are not kept. Raster only; SVG is rejected.

Status: planned.

#### Scenario: SVG rejected
- **WHEN** a client uploads an SVG
- **THEN** the system responds 415

### Requirement: Deduplication
Image metadata SHALL include a sha256 so identical files are stored once.

Status: planned.

#### Scenario: Same file twice
- **WHEN** the same bytes are uploaded twice
- **THEN** one stored file is referenced

### Requirement: Serving
`GET /v1/images/{id}?size=thumb|full` SHALL be cacheable forever. Public images are readable without a token; others need one. `DELETE` removes an image only when nothing references it.

Status: planned.

#### Scenario: Referenced image
- **WHEN** a client deletes an image still used by a bean
- **THEN** the system responds 409

### Requirement: Storage abstraction
Files SHALL live on local disk behind a storage trait so S3-compatible storage can replace it.

Status: planned.

#### Scenario: Swap backend
- **WHEN** another storage implementation is configured
- **THEN** no API or schema change is needed
