## Why

The API has no storage and no notion of a caller. Everything after this (gear, brews, recipes, sync) needs Postgres, migrations and an authenticated user, so this change lays that foundation and proves it with a first catalog slice.

## What Changes

- Postgres via `sqlx` (pure Rust, async, plain SQL migrations embedded in the binary); migrations run at startup.
- Schema: `app_user` (role `admin`/`user`), `api_token` (SHA-256 hashed, per device, soft-revoked), `roaster` and `bean` (shared catalog, `created_by`).
- `POST /v1/auth/tokens` (username and password, returns a bearer token once) and `DELETE /v1/auth/tokens/{id}`.
- Bearer-token extractor: handlers that take it require a valid token, all other routes stay public.
- Catalog slice: public `GET` for roasters and beans (beans filter by `barcode`), authenticated `POST`, and `PUT /v1/beans/{id}` limited to the creator or an admin.
- First admin comes from `TAZZA_ADMIN_USERNAME` / `TAZZA_ADMIN_PASSWORD` when the user table is empty.
- CI runs the tests against a Postgres service container.

## Impact

- Affected specs: `auth`, `ops`.
- Affected code: `api/` (new modules, `migrations/`, Dockerfile, `openapi.json`), `.github/workflows/ci.yml`.

## Out of scope

User signup or admin user management, rate limiting on token endpoints, upload size limits, the "referenced by another user's bag" edit block (needs bags), catalog delete, `updated_since` and `/v1/sync`, grinder and brewer models, personal tables, origins, Shopify import, TLS to Postgres, OTLP export.
