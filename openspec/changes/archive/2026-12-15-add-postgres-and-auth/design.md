## Decisions

- **sqlx over diesel or SeaORM.** Async without a wrapper, no DSL to learn for a schema this small, plain-SQL migrations, and no native dependency (no libpq), which suits the distroless image. Queries use the runtime API with static SQL strings rather than `query!`, so builds and CI need no database or offline cache. Integration tests use `#[sqlx::test]`, which gives each test its own database and applies the migrations.
- **Password login for token issuance.** Per-device tokens need some first credential. Users get an argon2id password hash; unknown usernames are verified against a dummy hash so timing does not reveal them. OIDC or passkeys can replace this later.
- **Token format.** `tzz_` plus 32 random bytes, base64url. Only the SHA-256 hash is stored; a fast hash is fine because the token is high entropy. `last_used_at` is updated on each authenticated request.
- **Ids.** Users and tokens get server-generated UUIDv7 (they never sync); catalog rows take the client-generated id from the request body.
- **Public versus authenticated.** Authentication is a handler argument (`AuthUser`), so a route is public unless its handler asks for the caller. Public routes ignore the `Authorization` header.
- **No TLS to Postgres.** The database sits next to the API on the home server; add a rustls feature when that changes.
- **Login cost is bounded, passwords are not.** At most 4 argon2 verifications run at once (about 19 MiB each) and the token endpoint accepts bodies up to 64 KiB. There is no password length limit. Per-IP rate limiting is still open.
