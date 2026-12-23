# Spec Delta

## ADDED Requirements

### Requirement: Adding from the list
The bean list screen SHALL offer to add a bean, also when the catalog is empty. Once a bean is added, the list SHALL include it without a restart and without a loading state in place of the beans already shown. When that update fails, the list SHALL keep its beans and update again the next time it is shown.

#### Scenario: Empty catalog
- **WHEN** the catalog has no beans
- **THEN** the list screen offers to add one

#### Scenario: New bean in the list
- **WHEN** the user adds a bean and goes back to the list
- **THEN** the list includes the new bean, with the name of its roaster

#### Scenario: Update fails
- **WHEN** a bean was added but the list cannot be loaded again
- **THEN** the beans from before stay shown, and the list is loaded again the next time it is shown
