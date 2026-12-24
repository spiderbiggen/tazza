# Spec Delta

## MODIFIED Requirements

### Requirement: Catalog ownership and roles
Catalog rows SHALL carry `created_by`. A user with role `admin` MAY edit any shared row, also a built-in one. A user with role `user` MAY add rows and edit or delete their own until another user references them. A row that anything still refers to MUST NOT be deleted, and nothing can refer to a deleted row.

#### Scenario: Edit blocked once referenced
- **WHEN** a user edits their own bean after another user's bag references it
- **THEN** the system rejects the edit with 403 and the bean is unchanged

#### Scenario: Only own references
- **WHEN** a user edits their own bean that only their own bags and brews reference
- **THEN** the edit succeeds

#### Scenario: Replace another user's row
- **WHEN** a user without the admin role sends a bean or roaster with the id of one that another user added
- **THEN** the system responds 403 and the row is unchanged

#### Scenario: Delete a mistake
- **WHEN** a user deletes a bean they added that has no bags, brews or recipes
- **THEN** the system responds 204, and the bean is no longer listed

#### Scenario: Delete a row in use
- **WHEN** a user deletes their own bean that only their own bag references, or an admin deletes a roaster that has beans
- **THEN** the system responds 409 and the row stays

#### Scenario: Reference to a deleted row
- **WHEN** a user adds a bag of a deleted bean
- **THEN** the system responds 422

#### Scenario: Built-in row
- **WHEN** a user without the admin role edits a built-in grinder model
- **THEN** the system responds 403

### Requirement: Bean filters
`GET /v1/beans` SHALL accept `roaster_id`, `roast_level`, `origin_country`, `process` and `flavor_tags` (comma-separated) filters, and a search `q`, combined with AND. A bean MUST match `flavor_tags` when it has any of the listed tags. Each word of `q` MUST be in the name, roaster, origin, process, variety or flavour notes, ignoring case.

#### Scenario: Any tag matches
- **WHEN** a client requests `GET /v1/beans?flavor_tags=fruity,roasted`
- **THEN** beans with the fruity tag or the roasted tag are returned

#### Scenario: Search
- **WHEN** a client requests `GET /v1/beans?q=kiln+washed`
- **THEN** the washed beans of the roaster "Kiln" are returned

## ADDED Requirements

### Requirement: Adding models
Users SHALL be able to add grinder and brewer models. A grinder model MUST have a brand, a name and a main dial with a minimum below its maximum and a step above zero, and MUST have a fine dial exactly when its setting type is `coarse_fine`. A brewer model MUST have a brand, a name, a category and a temperature control.

#### Scenario: New grinder model
- **WHEN** a user sends a grinder model with clicks from 0 to 40
- **THEN** the system responds 201, and everyone can add that grinder to their gear

#### Scenario: Fine dial missing
- **WHEN** a user sends a `coarse_fine` model without a fine dial
- **THEN** the system responds 422
