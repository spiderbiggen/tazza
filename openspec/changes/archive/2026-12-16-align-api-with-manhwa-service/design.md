## Decisions

- **Same shape, not a copy.** Only what applies to one binary and a few tables is taken over: the toolchain pin, lints, the `data` contract (SQL in one crate, typed errors, callers own transactions), the layered server with a layering test, and the CI and Docker tooling. The `domain` crate is left out because the data crate's row types are enough while there is one consumer.
- **Opaque device tokens stay.** `manhwa-service` uses JWT access tokens with refresh tokens. The auth spec asks for revocable per-device tokens stored hashed, which opaque tokens give with immediate revocation, so authentication is not changed here.
- **`PG*` variables at runtime.** The pool is built from `PgConnectOptions::new()`, which reads the libpq variables including `PGSSLMODE`, and TLS uses rustls with aws-lc-rs, like `manhwa-service`. `DATABASE_URL` is still what sqlx needs at compile time and for `#[sqlx::test]`.
- **Dated migration names.** The initial migration is split into `users_and_tokens` and `catalog` with timestamps like the other repository; it can still be reshaped because nothing is deployed.
- **No `.sqlx` freshness job.** CI builds against the committed cache like `manhwa-service`; a stale entry is caught when someone runs `cargo sqlx prepare`, which also removes unused entries.
- **Docker.** `Local.Dockerfile` is the from-source build. The prebuilt static image (`service.Dockerfile`) arrives with the release workflow.
