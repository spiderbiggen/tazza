# Spec Delta

## MODIFIED Requirements

### Requirement: Choice of grinder
The form SHALL select the grinder of the latest espresso with the bean, or the user's only grinder. With several grinders the user can choose another. Without any, the form SHALL say that a grinder is needed and SHALL NOT be savable. The form SHALL always offer to add a grinder.

#### Scenario: One grinder
- **WHEN** the user has one grinder
- **THEN** it is selected without asking

#### Scenario: No grinder
- **WHEN** the user has no grinder
- **THEN** the form says a grinder has to be added first, and offers to add one

## ADDED Requirements

### Requirement: Grinder added from the log form
After the user adds a grinder from the log form, the form SHALL be shown again with that grinder selected and an empty grind setting. Every other value the user entered SHALL be kept.

#### Scenario: First grinder
- **WHEN** a user without a grinder adds one from the log form
- **THEN** the log form shows it as selected and asks for its grind setting

#### Scenario: Another grinder
- **WHEN** the user has typed a dose of 18 g and notes, and adds a second grinder
- **THEN** the second grinder is selected, the grind setting is empty, and the dose and notes are unchanged

#### Scenario: Adding abandoned
- **WHEN** the user goes back from the grinder form without saving
- **THEN** the log form is unchanged

#### Scenario: Grinders fail to load afterwards
- **WHEN** the grinder is stored but the log form cannot load it
- **THEN** the form keeps its values, says so and offers a retry
