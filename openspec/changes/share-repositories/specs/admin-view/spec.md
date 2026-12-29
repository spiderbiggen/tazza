# Spec Delta

## MODIFIED Requirements

### Requirement: Managing the catalog
The admin view SHALL let an admin search the catalog, and add, correct and delete its beans, roasters, grinder models and brewer models, and import from a shop. Bags, brews and the user's own gear SHALL NOT be offered, and the catalog SHALL NOT mark beans in the admin's bags or filter on them.

#### Scenario: Correct a bean
- **WHEN** an admin chooses a bean that someone else added
- **THEN** its form opens, with the stored values

#### Scenario: Nothing personal
- **WHEN** the catalog is shown in the admin view
- **THEN** it has no button to add a bag or gear

#### Scenario: Admin with bags
- **WHEN** an admin has an open bag of a bean and opens the catalog in the admin view
- **THEN** the bean is not marked, and there is no filter for the user's bags
