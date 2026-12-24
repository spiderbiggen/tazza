# Spec Delta

## MODIFIED Requirements

### Requirement: Bean list
The catalog SHALL list beans in the order the API returns them, without requiring a login. Each row SHALL show the bean's name, its roaster and origin, its tasting notes and its roast level, and SHALL leave out any of these the bean does not have.

#### Scenario: Complete bean
- **WHEN** the list shows a bean with a roaster, origin, tasting notes and roast level
- **THEN** its row shows the name, "roaster · origin", the notes and a roast meter

#### Scenario: Bean with only a name
- **WHEN** the list shows a bean that has nothing but a name
- **THEN** its row shows the name, with no placeholder text, stray separator or roast meter

#### Scenario: Logged out
- **WHEN** a logged-out user opens the catalog
- **THEN** the beans load and are shown

### Requirement: Loading and empty states
The app SHALL show a loading indicator while beans are first loaded, and SHALL tell the user when the catalog has no beans, also when it has other things and "Beans" is chosen.

#### Scenario: Empty catalog
- **WHEN** the API returns no beans
- **THEN** the catalog says there are no beans yet, and shows no error

### Requirement: Adding from the list
The catalog screen SHALL offer to add a bean, also when the catalog is empty. Once a bean is added, the list SHALL include it without a restart and without a loading state in place of the beans already shown. When that update fails, the list SHALL keep its beans and update again the next time it is shown.

#### Scenario: Empty catalog
- **WHEN** the catalog has no beans
- **THEN** the catalog screen offers to add one

#### Scenario: New bean in the list
- **WHEN** the user adds a bean and goes back to the list
- **THEN** the list includes the new bean, with the name of its roaster

#### Scenario: Update fails
- **WHEN** a bean was added but the list cannot be loaded again
- **THEN** the beans from before stay shown, and the list is loaded again the next time it is shown
