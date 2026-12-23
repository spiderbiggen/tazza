# Tasks

## 1. Data

- [ ] 1.1 Add the migration for `brewer`, `user_brewer` and `brew.user_brewer_id` with the built-in models, the queries and the functions, and refresh the sqlx cache; verify the offline build works

## 2. API

- [ ] 2.1 List brewer models without a token; verify a test covers the built-in ones
- [ ] 2.2 Add listing, adding, replacing and deleting own brewers, and deleting own grinders; verify tests cover the fields, another model, an unknown model, deleting twice, and other users' gear
- [ ] 2.3 Accept `user_brewer_id` on a brew; verify tests cover an own brewer, none, one of another user and a deleted one, and that brews outlive their gear

## 3. Contract and docs

- [ ] 3.1 Regenerate `api/openapi.json` and update `README.md`; verify the app still builds and its tests pass
