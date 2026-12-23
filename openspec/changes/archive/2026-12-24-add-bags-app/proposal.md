# Proposal

## Why

The API stores bags, but the app does not know them. The user cannot see which coffees are at home, how much is left, or whether a fresh roast has rested long enough, and a logged espresso does not count towards a bag.

## What Changes

- Add a bottom bar with Bags and Beans, so the app has more than one main screen.
- Add "My bags": the open bags with the grams left and the rest status, and the finished ones grouped per bean with a search, the average score and a way to buy the coffee again.
- Add a bag of a bean with its roast date and size, and correct both later.
- Add a bag's screen with the bean's facts, the days since roasting, what is left and the brews of the bean, from which the user brews, finishes, reopens or deletes the bag.
- Choose the bag in the log form, so its dose counts towards the bag.

### Out of scope

- Home, Catalog and Gear in the bottom bar. Later changes add them; until then the bean list is the catalog, and the app still opens on it.
- Recipes on the bag's screen, and a rest window of their own. The default of 7 to 28 days is used.
- The price, purchase date, opened date and notes of a bag. The app keeps them when it saves a bag, but does not show them.
- Photos, scanning a barcode, and adding a bean from the bag form. A bean is added first, as now.
- Offline use, and the layouts for wide windows.

## Capabilities

### New Capabilities

- `bag-tracking`: how the user follows their own bags in the app.
- `app-navigation`: the main screens of the app and how to move between them.

### Modified Capabilities

- `brew-logging`: the log form offers the open bags of the bean.
- `bean-browsing`: the detail screen offers to add a bag.
- `app-login`: bags ask for a login and continue after it.

## Impact

- App: `domain` (bags, grams left, rest status), `data` (repository, mapping), `design` (navigation bar and icons), `presentation` (three screens, log form, navigation).
- `domain` gains `kotlinx-datetime` for dates without a time.
- No API or database changes.
