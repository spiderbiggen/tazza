## MODIFIED Requirements

### Requirement: Finishing and correcting a bag
From a bag's screen the user SHALL be able to finish it, reopen it, and open a form to correct its roast date and size. The form SHALL offer to delete the bag after confirming. Fields the app does not show MUST keep their values. A failure SHALL be shown and leave the bag as it was.

#### Scenario: Finish
- **WHEN** the user finishes a bag
- **THEN** it is stored as finished today and is listed with the finished bags

#### Scenario: Reopen
- **WHEN** the user reopens a finished bag
- **THEN** it has no finish date and is listed with the open bags

#### Scenario: Correct the roast date
- **WHEN** the user changes the roast date of a bag that has a price
- **THEN** the new date is stored and the price is unchanged

#### Scenario: Delete
- **WHEN** the user deletes a bag from its form and confirms
- **THEN** My bags is shown without it, and its brews stay with the bean

#### Scenario: Server unreachable
- **WHEN** finishing a bag fails because the server cannot be reached
- **THEN** the screen says so and the bag is still open

#### Scenario: Deleting fails
- **WHEN** deleting a bag fails
- **THEN** the form says why and that the bag is not changed
