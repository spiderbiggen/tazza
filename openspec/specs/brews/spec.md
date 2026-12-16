# Brew Log Specification

## Purpose
The brew log: the data that cannot be recreated, and the input to grind nudges.

## Requirements

### Requirement: Logging a brew
A brew SHALL record bean, optional bag, user grinder, optional brewer, method, optional recipe, actual dose, yield, optional temperature, time, grind setting, a rating of `sour`, `balanced` or `bitter`, an optional 1-5 score and taste tags.

Status: planned.

#### Scenario: Log without a bag
- **WHEN** a client posts a brew with no `bag_id`
- **THEN** the brew is saved

### Requirement: Filtering
`GET /v1/brews` SHALL filter by bean, grinder, method and date range.

Status: planned.

#### Scenario: By bean
- **WHEN** a client filters by `bean_id`
- **THEN** only that bean's brews are returned
