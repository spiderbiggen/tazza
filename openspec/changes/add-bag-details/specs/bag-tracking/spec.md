# Spec Delta

## ADDED Requirements

### Requirement: Purchase, opening and notes
When adding or correcting a bag the user SHALL be able to enter when it was bought and opened, its price and notes, and to clear them again. All are optional. The dates MUST NOT be after today, and a finished bag MUST NOT be opened after it was finished. A price SHALL be zero or more, without a currency. The bag's screen SHALL show those that are known.

#### Scenario: Bought today
- **WHEN** the user adds a bag, chooses "Bought today" and enters a price of 14,50
- **THEN** the bag's screen shows today as the purchase date and 14.50 as the price

#### Scenario: Not a price
- **WHEN** the user enters "abc" as the price
- **THEN** it is marked as wrong and the form cannot be saved

#### Scenario: Finished bag
- **WHEN** a bag was finished on 20 November and the user picks the date it was opened
- **THEN** days after 20 November cannot be chosen

#### Scenario: Clear the notes
- **WHEN** the user removes the text of the notes and saves
- **THEN** the bag has no notes
