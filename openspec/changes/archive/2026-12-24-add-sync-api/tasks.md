# Tasks

## 1. Edits

- [x] 1.1 Add the column and trigger; verify a test covers every table with a `deleted_at` and an `owner_id` or `created_by`
- [x] 1.2 Accept the time of an edit on every write of a client-made id; verify tests cover an earlier, equal, later and future edit, a deletion and the tags of a bean

## 2. Reading changes

- [x] 2.1 Accept `updated_since` on the lists; verify a test covers each list
- [x] 2.2 Add `GET /v1/sync`; verify tests cover the first call, changes, deletions, shared rows and another user

## 3. Checks

- [x] 3.1 Run the checks of the API and the app
