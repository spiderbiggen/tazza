# Spec Delta

## ADDED Requirements

### Requirement: Who is logged in
`GET /v1/me` SHALL return the id and username of the user the token belongs to, and whether they are an admin.

#### Scenario: Own rows
- **WHEN** a client compares the id with the `created_by` of a bean
- **THEN** it knows whether the user added that bean
