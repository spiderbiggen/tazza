# Spec Delta

## MODIFIED Requirements

### Requirement: Public catalog reads
The system SHALL let anyone read roasters, beans, grinder models, brewer models, origins, built-in methods and the public images attached to them without a token. All catalog writes MUST require a token.

Status: partial. Roasters and beans are built; grinder and brewer models, origins, built-in methods and images are not.

#### Scenario: Anonymous bean lookup
- **WHEN** a client without a token requests `GET /v1/beans/{id}`
- **THEN** the system returns the bean

#### Scenario: Anonymous write rejected
- **WHEN** a client without a token sends `PUT /v1/beans/{id}`
- **THEN** the system responds 401

### Requirement: Catalog ownership and roles
Catalog rows SHALL carry `created_by`. A user with role `admin` MAY edit any shared row. A user with role `user` MAY add rows and edit or delete their own until another user references them.

Status: partial. Creator-or-admin edits are built for beans and roasters; the block once another user's bag references the row and deletes are not.

#### Scenario: Edit blocked once referenced
- **WHEN** a user edits their own bean after another user's bag references it
- **THEN** the system rejects the edit with 403

#### Scenario: Replace another user's row
- **WHEN** a user without the admin role sends a bean or roaster with the id of one that another user added
- **THEN** the system responds 403 and the row is unchanged
