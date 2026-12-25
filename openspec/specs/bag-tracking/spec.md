# bag-tracking Specification

## Purpose

How the user follows the bags of coffee they own in the app: what is open, how fresh it is, how much is left and what was finished.

## Requirements

### Requirement: Open bags
The app SHALL list the user's bags that are not finished, in the order the API returns them, each with the bean's name, origin and roast level, the grams left and the rest status. It SHALL leave out what is not known. Without open bags it SHALL say so and offer to add one.

#### Scenario: Bag with every fact
- **WHEN** a 250 g bag of a Colombian bean was roasted 10 days ago and 36 g of it was brewed
- **THEN** its row shows the bean, "Colombia", the roast meter, "214 g left" and "In peak window"

#### Scenario: Bag with only a bean
- **WHEN** a bag has no roast date and no weight
- **THEN** its row shows the bean without grams left or status

#### Scenario: No open bags
- **WHEN** the user has no open bags
- **THEN** the screen says so and offers to add one

#### Scenario: After a brew
- **WHEN** the user logs a brew of 18 g from a bag and returns to the list
- **THEN** the bag has 18 g less

### Requirement: Rest status
A bag SHALL be resting until 7 days after its roast date, in its peak window until 28 days after it, and past its peak from then on. The status SHALL be shown as text. A resting bag SHALL show in how many days it is ready.

#### Scenario: Resting
- **WHEN** a bag was roasted 3 days ago
- **THEN** its status is "Resting · ready in 4 d"

#### Scenario: First and last day of the window
- **WHEN** a bag was roasted 7 or 28 days ago
- **THEN** its status is "In peak window"

#### Scenario: Past the peak
- **WHEN** a bag was roasted 29 days ago
- **THEN** its status is "Past peak"

### Requirement: Grams left
The grams left SHALL be the weight of the bag less the doses of the user's brews from it, and MUST NOT go below zero.

#### Scenario: More brewed than the bag held
- **WHEN** the doses from a 250 g bag add up to 256 g
- **THEN** the bag has 0 g left

### Requirement: Finished bags
The app SHALL show finished bags grouped per bean, with the number of bags and brews and the average score of the brews from them. A group SHALL open to show each bag with its roast and finish dates, its brews and its average score. The user SHALL be able to search the groups by bean or roaster, and to buy the coffee again, which opens the form for a new bag of that bean.

#### Scenario: Two bags of one bean
- **WHEN** the user finished two bags of a bean, with brews scored 5 and 4 from the first and 3 from the second
- **THEN** one row shows the bean with 2 bags, 3 brews and 4 stars

#### Scenario: Without scores
- **WHEN** no brew from the finished bags has a score
- **THEN** no stars are shown

#### Scenario: Search
- **WHEN** the user searches for part of a roaster's name in another case
- **THEN** only the beans of that roaster are shown

#### Scenario: Buy again
- **WHEN** the user buys a finished coffee again
- **THEN** the form for a new bag of that bean opens, and its earlier brews stay with the bean

### Requirement: Adding a bag
The user SHALL be able to add a bag of a bean from the bean's screen, with an optional roast date and size. The form SHALL offer common dates and sizes and also take any date up to today and any size above zero. Once a roast date is chosen it SHALL say what that means for the coffee. After saving, My bags SHALL be shown.

#### Scenario: Only the bean
- **WHEN** the user saves without a roast date or size
- **THEN** the bag is stored with only its bean

#### Scenario: Roasted yesterday
- **WHEN** the user chooses "Yesterday"
- **THEN** the form shows that date and from when the coffee is at its best

#### Scenario: Another size
- **WHEN** the user chooses another size and enters 227
- **THEN** the bag is stored with 227 g

#### Scenario: Invalid size
- **WHEN** the user chooses another size and leaves it empty or enters zero
- **THEN** the form cannot be saved

### Requirement: A bag's screen
Opening a bag SHALL show the bean's facts, the bag's roast date and days since, its status, the grams left of its size, about how many brews that is at the latest dose, the next grind and the brews of the bean. For an open bag it SHALL offer to brew it.

#### Scenario: Brews left
- **WHEN** 100 g is left and the latest dose of the bean was 18 g
- **THEN** the screen says about 5 brews

#### Scenario: Not brewed yet
- **WHEN** the bean has no brews
- **THEN** the grams left are shown without a number of brews

#### Scenario: Brew the bag
- **WHEN** the user chooses to brew the bag
- **THEN** the log form opens with that bag selected

#### Scenario: Bag no longer exists
- **WHEN** the bag was deleted elsewhere
- **THEN** the screen says it no longer exists and offers to go back

### Requirement: Finishing and correcting a bag
From a bag's screen the user SHALL be able to finish it, reopen it, and open a form to correct its roast date and size. The form SHALL offer to delete the bag after confirming. Fields the app does not show MUST keep their values. A failure SHALL be shown and leave the bag as it was.

#### Scenario: Finish
- **WHEN** the user finishes a bag
- **THEN** it is stored as finished today and is listed with the finished bags

#### Scenario: Reopen
- **WHEN** the user reopens a finished bag
- **THEN** it has no finish date and is listed with the open bags

#### Scenario: Correct the roast date
- **WHEN** the user changes the roast date of a bag that has a price
- **THEN** the new date is stored and the price is unchanged

#### Scenario: Delete
- **WHEN** the user deletes a bag from its form and confirms
- **THEN** My bags is shown without it, and its brews stay with the bean

#### Scenario: Server unreachable
- **WHEN** finishing a bag fails because the server cannot be reached
- **THEN** the screen says so and the bag is still open

#### Scenario: Deleting fails
- **WHEN** deleting a bag fails
- **THEN** the form says why and that the bag is not changed

### Requirement: Keeping an unsaved bag
The bag form SHALL keep the entered values when saving fails, and on Android also through rotation and the system ending the app in the background. Trying again MUST NOT store the bag twice.

#### Scenario: Response lost
- **WHEN** the server stored the bag but the app did not receive the response, and the user tries again
- **THEN** one bag is stored, with the values of the last attempt

### Requirement: Recipes for a bag
The screen of an open bag SHALL list the recommended recipe for each method that the user has a brewer for or has brewed with, or for all methods when there are none of these. Each SHALL show the dose, the target, and the temperature and grind setting when they are known. Choosing one SHALL start its timer with that bag. Without recipes nothing SHALL be shown, and a failure to load them SHALL NOT hide the bag.

#### Scenario: Start from the bag
- **WHEN** the user chooses the pour-over recipe on the screen of a bag
- **THEN** the timer for that recipe is shown, and logging the brew leads back to the bag

#### Scenario: Only what can be brewed
- **WHEN** the user has a V60 and no espresso machine, and never brewed an espresso
- **THEN** the pour-over recipe is listed and the espresso is not

#### Scenario: Finished bag
- **WHEN** the bag is finished
- **THEN** no recipes are shown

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

### Requirement: Choosing the bean for a bag
"Add bag" on Home and My bags SHALL ask which bean it is, with only the beans of the catalog, a search and on Android the scan of a barcode. Choosing one SHALL open the form for a bag of it. A bean that is not there SHALL be possible to add, after which the form for its bag opens. When nothing matches the search, the new bean SHALL start with that name.

#### Scenario: Known bean
- **WHEN** the user adds a bag and chooses a bean
- **THEN** the form for a new bag of that bean opens, and going back leads to the choice

#### Scenario: New bean
- **WHEN** nothing matches the search and the user adds a new bean
- **THEN** the bean has the name that was searched for, and the form for a bag of it opens once it is saved

#### Scenario: Scan
- **WHEN** the user scans the barcode of one known bean
- **THEN** the form for a bag of that bean opens
