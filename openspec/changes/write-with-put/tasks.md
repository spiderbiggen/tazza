# Tasks

## 1. Create and replace with PUT

- [ ] 1.1 Let `PUT /v1/beans/{id}` create or replace, and remove `POST /v1/beans`; verify tests cover 201, 200 on a repeat, a cleared optional field, another user's bean (403, and 200 for an admin), a deleted bean (404), an unknown tag that leaves nothing stored, and two simultaneous requests with one id
- [ ] 1.2 Add `PUT /v1/roasters/{id}` with the same rules, and remove `POST /v1/roasters`; verify the same cases, except tags
- [ ] 1.3 Update the convention in `api/AGENTS.md`, `openapi.json` and the `.sqlx` cache; verify the OpenAPI drift check passes and no `POST` for beans or roasters is left in code, tests or docs

## 2. Integration checks

- [ ] 2.1 Run the API and app checks that CI runs, including the tests that need Postgres and the app build against the regenerated client; verify all pass

## Workflow follow-up

- Run `openspec validate --all --strict` before committing.
- Archive the change after the pull request is approved.
