# Tasks

## 1. Data

- [x] 1.1 Add the migration for `recipe`, `grind_range`, `method.owner_id` and `brew.recipe_id` with the built-in rows, the queries and the functions, and refresh the sqlx cache; verify the offline build works

## 2. API

- [x] 2.1 Add listing, adding, replacing and deleting own methods; verify tests cover a blank name, built-in methods, and other users' methods
- [x] 2.2 Add reading public recipes, and listing, adding, replacing and deleting own ones; verify tests cover every field, each invalid value, sharing, and other users' recipes
- [x] 2.3 Accept `recipe_id` and own methods on a brew; verify tests cover built-in, own, shared, private and deleted ones

## 3. Contract and docs

- [x] 3.1 Regenerate `api/openapi.json` and update `README.md`; verify the app still builds and its tests pass
