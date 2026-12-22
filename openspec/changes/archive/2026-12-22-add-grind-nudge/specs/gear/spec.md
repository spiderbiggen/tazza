# Spec Delta

## ADDED Requirements

### Requirement: Meaning of a step
The step of a grinder model's dial SHALL be the smallest change worth making, in the units shown on the dial. On a grinder with clicks or marks this is usually one of them; a stepless grinder SHALL have a step too. A setting between two steps MUST be accepted when it is inside the range.

#### Scenario: Stepless grinder
- **WHEN** a stepless grinder's dial shows micrometres and its model has a step of 10
- **THEN** one step from 250 is 240 or 260

#### Scenario: Between two steps
- **WHEN** a client sends a brew with setting 14.3 for a grinder that goes from 1 to 60 with a step of 1
- **THEN** the brew is saved with 14.3
