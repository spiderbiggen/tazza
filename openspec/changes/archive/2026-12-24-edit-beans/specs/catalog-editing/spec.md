# Spec Delta

## ADDED Requirements

### Requirement: Correcting a bean
A user SHALL be offered to change the beans they added, and an admin all of them, with the form for a new bean. It SHALL start with the stored values, and a roast level that the app does not know SHALL stay as it is until the user chooses one. The form SHALL NOT be shown when the name of the bean's roaster cannot be loaded, but a retry. A refusal because others use the bean SHALL be explained, and the values kept.

#### Scenario: Other roaster
- **WHEN** the user clears the roaster of their bean, chooses another and saves
- **THEN** the bean refers to the other roaster and its other facts are unchanged

#### Scenario: Roaster cannot be loaded
- **WHEN** the bean loads but its roaster does not
- **THEN** a message and a retry are shown, not a form without a roaster

#### Scenario: Used by others
- **WHEN** someone else has added a bag of the bean since
- **THEN** the form says it can no longer be changed, because others use it

### Requirement: Deleting a bean
Whoever may change a bean SHALL be able to delete it after confirming it. The app SHALL say that it disappears for everyone, and SHALL then show the screen from which the bean was opened. A bean that is still used SHALL stay, and the app SHALL say why.

#### Scenario: Added twice
- **WHEN** the user opens a bean from the catalog, deletes it and confirms
- **THEN** the catalog is shown without it

#### Scenario: Bean with a bag
- **WHEN** the user deletes a bean of which there is a bag
- **THEN** the form says it is still used, and the bean stays
