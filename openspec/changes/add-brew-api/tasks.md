# Tasks

## 1. Methods and grinder models

- [x] 1.1 Add a migration with the `method`, `grinder`, `user_grinder` and `brew` tables, constraints, the brew index and the built-in rows; verify it applies to an empty database and to one that has the current migrations and a bean
- [x] 1.2 Add `GET /v1/methods` and `GET /v1/grinders`, with queries, `.sqlx` cache and `openapi.json`; verify tests read both without a token and find the Smart Grinder Pro once, with its range, `finer_is` and alias

## 2. Own grinders

- [x] 2.1 Add `GET /v1/me/grinders` and `PUT /v1/me/grinders/{id}` for a new grinder; verify tests cover a created grinder, an unknown model (422), no token (401), and a list without other users' grinders
- [x] 2.2 Let `PUT /v1/me/grinders/{id}` replace nickname, `calibrated_at` and notes; verify tests cover an edit, a repeat, another user's grinder (404, also for an admin), and another model (422)

## 3. Brews

- [x] 3.1 Add the grind setting check to the application layer; verify unit tests cover both ends of the range, just outside it, and `fine` missing and present for all three setting types
- [x] 3.2 Add `PUT /v1/brews/{id}`; verify tests cover only the required fields, all fields, missing and zero dose, an unknown rating, a score outside 1-5, an unknown bean and method, another user's grinder, a repeat with other values, another user's brew (404, also for an admin) and no token
- [x] 3.3 Add `GET /v1/brews` with its filters; verify tests cover each filter, a combination, the edges of the date range, the order, and that an admin sees only their own
- [x] 3.4 Document in `README.md` how to log in, add a bean, add a grinder, record a calibration and log a brew by hand; verify each command works as written against a local server

## 4. Integration checks

- [x] 4.1 Run the API and app checks that CI runs, including the tests that need Postgres and the app build against the regenerated client; verify all pass

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- Archive the change after the pull request is approved.
- Before releasing, take a `pg_dump` of the production database. After it, add the grinder and log one brew.
