# Spec Delta

## MODIFIED Requirements

### Requirement: Adding from the list
The catalog screen SHALL offer to add something, also when the catalog is empty. Once a bean, roaster or model is added, changed or deleted, the list SHALL show that without a restart and without a loading state in place of the beans already shown. When that update fails, the list SHALL keep its beans and update again the next time it is shown.

#### Scenario: Empty catalog
- **WHEN** the catalog has no beans
- **THEN** the catalog screen offers to add something

#### Scenario: New bean in the list
- **WHEN** the user adds a bean and goes back to the list
- **THEN** the list includes the new bean, with the name of its roaster

#### Scenario: Update fails
- **WHEN** a bean was added but the list cannot be loaded again
- **THEN** the beans from before stay shown, and the list is loaded again the next time it is shown
