# brew-logging Specification Delta

## ADDED Requirements

### Requirement: Choice of bag
The log form SHALL offer the user's open bags of the bean, by roast date. It SHALL start with the bag the user came from, otherwise the bag of the latest espresso with the bean when that is still open, otherwise the only open bag. The user SHALL be able to choose another or none. Without open bags the form SHALL NOT mention bags.

#### Scenario: From a bag
- **WHEN** the user opens the form from a bag's screen
- **THEN** that bag is selected and the brew is stored with it

#### Scenario: One open bag
- **WHEN** the user opens the form from the bean and has one open bag of it
- **THEN** that bag is selected

#### Scenario: New bag opened
- **WHEN** the latest espresso was from a bag that is finished, and two bags are open
- **THEN** no bag is selected and both are offered

#### Scenario: No bag
- **WHEN** the user deselects the bag and saves
- **THEN** the brew is stored without a bag
