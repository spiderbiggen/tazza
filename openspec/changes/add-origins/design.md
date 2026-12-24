# Design

## Decisions

### Cleaned up by hand, and part of a migration

The data is a collection of the Coffee Quality Institute's public reviews up to January 2018, published under the MIT licence. Its regions are free text with typing errors, duplicates, addresses and regions of the wrong country. The rows were therefore chosen and spelled by hand, once. Farms, companies and people were left out: the lookup does not need them.

Countries without a review in the data, such as Yemen, are not in the table. They can be added by a later migration, and the bean form accepts any text.

### The app loads the list once

There are about 220 rows, so the app loads them with the form and matches while the user types, without a request for each letter.

### A bean does not refer to an origin

The origin of a bean stays a text. A reference would refuse the origins that the table does not know.
