# Spec Delta

## MODIFIED Requirements

### Requirement: Logging from Home
Home SHALL offer to start a timer for the recommended recipe, and to log a brew with the chosen bag and method without one.

#### Scenario: Start a brew
- **WHEN** the user has chosen pour-over and starts the brew
- **THEN** the timer for the recommended recipe is shown

#### Scenario: Log an espresso
- **WHEN** the user has chosen a bag and espresso, and logs a brew
- **THEN** the log form opens for that bag

#### Scenario: Log a pour-over
- **WHEN** the user has chosen pour-over and logs a brew
- **THEN** the log form opens for pour-over with the recommended values
