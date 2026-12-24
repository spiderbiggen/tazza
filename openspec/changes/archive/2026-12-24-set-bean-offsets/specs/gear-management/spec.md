# Spec Delta

## ADDED Requirements

### Requirement: Offsets per bean
Below a usual setting the app SHALL list the beans of the user's open bags with how far each is from it, and let the user lower and raise that in steps of the dial that a nudge moves. The resulting setting MUST stay on that dial. Offsets of other beans SHALL stay as they are, and removing the usual setting removes its offsets.

#### Scenario: Finer for one bean
- **WHEN** the usual setting for espresso is 12 and the user lowers it by 2 for a bean that has no brews yet
- **THEN** Home starts at 10 for that bean, and at 12 for others

#### Scenario: End of the dial
- **WHEN** the usual setting with the offset is the lowest of the dial
- **THEN** it cannot be lowered further

#### Scenario: Finished bag
- **WHEN** a bean without an open bag has an offset and the user changes that of another bean
- **THEN** the offset of the first bean is still stored
