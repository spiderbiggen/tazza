# Tasks

## 1. Store

- [ ] 1.1 Add the store and its SQLite implementation; verify the same tests pass for SQLite and for the one in memory, and that rows survive reopening

## 2. Synchronizer

- [ ] 2.1 Send edits, or keep them when the server cannot be reached; verify tests cover the order, the time of the edit, a refused edit and an expired login
- [ ] 2.2 Fetch changes; verify tests cover the cursor, deletions, edits that wait and another user

## 3. Repositories

- [ ] 3.1 Read and write through the store; verify tests cover each repository with and without the server

## 4. Checks

- [ ] 4.1 Run the checks, and log a brew on an emulator without a server that arrives afterwards
