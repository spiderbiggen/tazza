## 1. Database
- [x] 1.1 sqlx pool, embedded migrations run at startup
- [x] 1.2 Migration for users, tokens, roasters, beans

## 2. Auth
- [x] 2.1 Password login issuing hashed per-device tokens, revocation
- [x] 2.2 Bearer extractor and bootstrap admin

## 3. Catalog slice
- [x] 3.1 Roaster and bean reads (public) and writes (token), creator-or-admin edit for beans

## 4. Contract and CI
- [x] 4.1 Regenerate `api/openapi.json` with the bearer security scheme
- [x] 4.2 Integration tests with `#[sqlx::test]`; CI Postgres service
- [x] 4.3 Dockerfile copies migrations
