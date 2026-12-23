# Design

## Context

The mockups show My bags, a bag's screen and the add form, with a bottom bar of four entries. The API returns only what is stored; what follows from it is worked out in the app's `domain` (see `app-architecture`).

## Decisions

### One back stack with the bean list at the bottom

Choosing an entry in the bar returns to the first screen and puts the chosen one on top. Back from another main screen therefore leads to the start and then out of the app, as Android recommends. The alternative, a stack per entry, keeps the place in each, but needs its own saved state and is not worth it for screens that load quickly. The bar is shown only on the main screens: the screens behind them have a main action at the bottom, which would otherwise sit on top of the bar.

### Dates without a time

A roast date is a day, not a moment, so `domain` uses `LocalDate` from `kotlinx-datetime`, like the API client. "Today" is the day in the device's time zone, passed in so tests can choose it.

### Rest status

Days since roasting under 7 is resting, 7 to 28 is the peak window and later is past the peak. These are the mockup's defaults. A bag without a roast date has no status. A roast date in the future, possible through the API, counts as resting.

### Grams left

The bag's weight less the doses of the brews that name it, and never below zero. It is not stored, as the data model says. Without a weight nothing is shown. When the brews cannot be loaded, the screen fails as a whole, because a full bag that is half empty would be wrong rather than incomplete.

### Nothing is chosen for the user in the add form

The mockup preselects today and 250 g. Both are optional in the API, and a preselected value that nobody looked at would make the rest status and the grams left wrong without a hint. The form starts empty and can be saved right away.

### One form to add and to correct

The same form edits a bag. It starts from the stored bag and replaces only the roast date and weight, so the fields the app does not show survive.

### Bags load each time they are shown

Logging a brew changes the grams left, so both screens load when they are shown and keep what they had until the new data is there, like the brews of a bean.
