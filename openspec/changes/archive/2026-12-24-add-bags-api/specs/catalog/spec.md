# Spec Delta

## MODIFIED Requirements

### Requirement: Catalog ownership and roles
Catalog rows SHALL carry `created_by`. A user with role `admin` MAY edit any shared row. A user with role `user` MAY add rows and edit or delete their own until another user references them.

Status: partial. Creator-or-admin edits are built for beans and roasters; the block once another user's bag or brew references the row is built for beans. Deletes are not built.

#### Scenario: Edit blocked once referenced
- **WHEN** a user edits their own bean after another user's bag references it
- **THEN** the system rejects the edit with 403 and the bean is unchanged

#### Scenario: Only own references
- **WHEN** a user edits their own bean that only their own bags and brews reference
- **THEN** the edit succeeds

#### Scenario: Replace another user's row
- **WHEN** a user without the admin role sends a bean or roaster with the id of one that another user added
- **THEN** the system responds 403 and the row is unchanged
