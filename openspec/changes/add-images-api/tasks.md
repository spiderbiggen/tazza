# Tasks

## 1. Storage

- [ ] 1.1 Add the table, the references from beans and roasters, and the queries; verify tests cover that a deleted photo cannot be attached
- [ ] 1.2 Turn an upload into the two sizes, and store them behind a trait; verify tests cover each format, orientation, metadata, transparency and hostile files

## 2. Endpoints

- [ ] 2.1 Add uploading, serving and deleting; verify tests cover duplicates, public and private photos, limits and photos in use
- [ ] 2.2 Regenerate `openapi.json`; verify the app still builds with it

## 3. Docs and checks

- [ ] 3.1 Document the folder and the volume, and give the containers one; verify an upload survives replacing the container
