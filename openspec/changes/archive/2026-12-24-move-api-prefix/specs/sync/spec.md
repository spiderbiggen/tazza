# Spec Delta

## MODIFIED Requirements

### Requirement: Incremental listing
List endpoints SHALL accept `updated_since` and then return only the rows that the server stored after that moment. `GET /api/v1/sync?since=` SHALL return the user's changed personal rows, the ids of their deleted rows, and the catalog rows they reference that changed or are new to them. Without `since` it SHALL return everything of the user. The catalog is not synced wholesale. The response MUST contain a cursor for the next call.

#### Scenario: Referenced catalog row
- **WHEN** a changed bag references a bean
- **THEN** the sync response includes that bean and its roaster

#### Scenario: Deleted row
- **WHEN** the user deleted a bag since the cursor
- **THEN** the sync response names its id among the deleted rows

#### Scenario: Edit that arrives late
- **WHEN** a device sends an edit that was made before the cursor of another device
- **THEN** the next sync of the other device includes that row

#### Scenario: Rows of another user
- **WHEN** another user changes a bag
- **THEN** the sync response does not mention it
