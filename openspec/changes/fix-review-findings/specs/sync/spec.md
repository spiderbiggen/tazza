# Spec Delta

## MODIFIED Requirements

### Requirement: Refused offline edits
When the server refuses an edit that waited, the app SHALL drop it and show what the server has. Edits after it SHALL still be sent. The main screens SHALL say how many edits were refused until the user closes that notice. An answer that there are too many requests, or a refusal by something in front of the API, MUST NOT drop an edit or a photo: they SHALL wait as if the server cannot be reached.

#### Scenario: Later edit on another device
- **WHEN** a bag was edited offline and later on another device
- **THEN** the app shows the edit of the other device after the next sync

#### Scenario: Unusable photo
- **WHEN** the server cannot use a photo that waited
- **THEN** its bean is sent without a photo, and the notice counts it

#### Scenario: Too many edits at once
- **WHEN** so many edits wait that a proxy answers 429 to some of them
- **THEN** those stay on the device and are sent later, in the same order

#### Scenario: Refused by a proxy
- **WHEN** a proxy answers 403 with a page of its own
- **THEN** the edit stays on the device and is sent later
