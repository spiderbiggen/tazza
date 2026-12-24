# bean-browsing Specification Delta

## MODIFIED Requirements

### Requirement: Bean detail
Tapping a bean SHALL open a screen that shows, read-only, its name, roaster, origin, process, variety, roast level, tasting notes and flavour tags by display name. Facts the bean does not have SHALL be left out. The screen SHALL also offer to log a brew of the bean and to add a bag of it.

#### Scenario: Open a bean
- **WHEN** the user taps a bean in the list
- **THEN** the detail screen for that bean opens and shows its facts

#### Scenario: Unknown roast level
- **WHEN** a bean's roast level is missing or not a known level
- **THEN** the detail screen shows a neutral thumbnail and no roast meter

#### Scenario: Logged out
- **WHEN** a logged-out user opens a bean
- **THEN** its facts are shown, and logging a brew and adding a bag are offered
