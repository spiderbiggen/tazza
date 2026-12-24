# Spec Delta

## ADDED Requirements

### Requirement: Origin of a bean
While the user types the origin of a bean, the form SHALL suggest countries whose name, or the name of one of their regions, matches, ignoring case and accents. Choosing a suggestion SHALL fill in the country. Any other origin SHALL be accepted too, and a failure to load the suggestions SHALL NOT be shown.

#### Scenario: Region on the bag
- **WHEN** the user types "yirga" and chooses "Yirgacheffe, Ethiopia"
- **THEN** the origin is "Ethiopia"

#### Scenario: Origin that is not known
- **WHEN** the user types an origin without suggestions and saves
- **THEN** the bean is stored with that origin
