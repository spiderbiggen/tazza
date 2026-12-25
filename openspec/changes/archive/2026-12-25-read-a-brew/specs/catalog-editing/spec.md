## MODIFIED Requirements

### Requirement: Add to catalog
The catalog SHALL offer to add something to it, after a login when the user is logged out. The user SHALL choose between a bean, a roaster, a grinder, a brewer and the beans of a shop, and SHALL be told that others can use what they add. While the catalog shows one kind, the form for that kind SHALL open without the choice. After saving, going back SHALL lead to the catalog, not to the choice or the form.

#### Scenario: Choose a kind
- **WHEN** a logged-in user chooses to add something and then "Roaster"
- **THEN** the form for a new roaster opens

#### Scenario: Back from a form
- **WHEN** the user goes back from the form without saving
- **THEN** the choice of what to add is shown

#### Scenario: Logged out
- **WHEN** a logged-out user chooses to add something
- **THEN** the login is shown, followed by the choice

#### Scenario: One kind
- **WHEN** the catalog shows only beans and the user chooses to add something
- **THEN** the form for a new bean opens
