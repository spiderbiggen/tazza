## Why

The app's catalog screen filters beans by roast, origin, process and flavour. Free-text `flavor_notes` cannot be filtered reliably, and origin needs to be a real country column. The initial migration is not merged yet, so the schema changes in place.

## What Changes

- Beans get `origin_country` (renamed from `origin`) and a fixed vocabulary of flavour tags (`flavor_tag`, seeded by the migration) linked through `bean_flavor_tag`; `flavor_notes` stays as free text.
- `GET /v1/flavor-tags` lists the tags; beans read and write `flavor_tags` as slugs.
- `GET /v1/beans` filters by `roast_level`, `origin_country`, `process` and `flavor_tags` (any match).

## Impact

- Affected specs: `catalog`.
- Affected code: `api/` migration, catalog module, tests, `openapi.json`.

## Out of scope

The "in my bags" filter (needs bags), a controlled vocabulary for roast level and process, origin region, tag management endpoints.
