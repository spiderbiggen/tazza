# Tasks

## 1. Data

- [ ] 1.1 Add the migration for `bag` and `brew.bag_id`, the queries and the functions for bags, and refresh the sqlx cache; verify the offline build works

## 2. API

- [ ] 2.1 Add listing, adding, replacing and deleting bags; verify tests cover each field, the filter, the order, invalid values, another bean, deleting twice, and other users' bags
- [ ] 2.2 Accept `bag_id` on a brew; verify tests cover an own bag, none, one of another bean, one of another user and a deleted one
- [ ] 2.3 Block edits of a bean that another user's bag or brew refers to; verify tests cover the creator, an admin, own bags, and a deleted bag of another user

## 3. Contract and docs

- [ ] 3.1 Regenerate `api/openapi.json` and update `README.md`; verify the app still builds and its tests pass
