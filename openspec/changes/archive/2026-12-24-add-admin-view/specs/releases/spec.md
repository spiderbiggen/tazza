# Spec Delta

## ADDED Requirements

### Requirement: Published admin view
A release SHALL publish the admin view as the image `tazza-admin` for amd64 and arm64, with the same tags as the API image.

#### Scenario: Stable tag
- **WHEN** the tag `v0.4.0` is pushed
- **THEN** `ghcr.io/spiderbiggen/tazza-admin:0.4.0` has the admin view of that version
