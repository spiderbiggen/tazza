## MODIFIED Requirements

### Requirement: Only for admins
The admin view SHALL ask for a login before it shows anything, unless the browser is still logged in, and SHALL show the catalog only to an admin. Another user SHALL be told so and be able to log out. The API MUST NOT rely on this check.

#### Scenario: Admin
- **WHEN** an admin logs in
- **THEN** the catalog is shown

#### Scenario: Other user
- **WHEN** a user who is not an admin logs in
- **THEN** the page says that it is only for admins and offers to log out

#### Scenario: Reload
- **WHEN** an admin loads the page again within 30 days
- **THEN** the catalog is shown without a login

#### Scenario: Logout without the server
- **WHEN** an admin logs out while the server cannot be reached
- **THEN** the page says that they are still logged in
