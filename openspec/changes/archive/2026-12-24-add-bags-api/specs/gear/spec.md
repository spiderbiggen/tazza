# Spec Delta

## MODIFIED Requirements

### Requirement: Bag versus bean
A Bag SHALL be one physical purchase of a Bean, holding roast date, purchase date, weight, price and opened and finished dates. Only the bean is required. Rebuying a coffee MUST add a Bag to the same Bean.

#### Scenario: Rebuy keeps history
- **WHEN** a user adds a second bag to an existing bean
- **THEN** brews and nudges for that bean include both bags

## ADDED Requirements

### Requirement: Managing own bags
A user SHALL be able to list their own bags with `GET /v1/bags`, optionally of one bean, the latest roast date first and bags without one last. They SHALL be able to add or replace one with `PUT /v1/bags/{id}` and delete one with `DELETE /v1/bags/{id}`. Every bag endpoint SHALL need a token and SHALL only reach the caller's own bags, also for an admin.

#### Scenario: Add a bag
- **WHEN** a user sends a bag with an existing bean and a new id
- **THEN** the system responds 201 and the bag is in their list

#### Scenario: Another bean
- **WHEN** a user sends their existing bag with another bean
- **THEN** the system responds 422 and the bag is unchanged

#### Scenario: Another user's bag
- **WHEN** a user replaces or deletes a bag that belongs to someone else
- **THEN** the system responds 404 and the bag is unchanged

#### Scenario: Delete a bag
- **WHEN** a user deletes a bag that has brews
- **THEN** the system responds 204, the bag is no longer listed, and its brews are unchanged

### Requirement: Valid bags
The weight of a bag MUST be above zero, its price MUST NOT be negative, and it MUST NOT be finished before it was opened. Anything else MUST be rejected with 422.

#### Scenario: Finished before opened
- **WHEN** a client sends a bag opened on 2026-12-10 and finished on 2026-12-09
- **THEN** the system responds 422 and saves nothing
