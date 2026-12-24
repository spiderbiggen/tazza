# Proposal

## Why

Recipes hold weights instead of a ratio, so that scaling one multiplies them. The `recipes` spec already says so, but nothing scales a recipe yet: a user who wants a bigger cup has to calculate the water and every pour.

## What Changes

- Home can make the recommended recipe with less or more coffee. The water or yield and the weights of the steps follow, in the timer and the log form too.

## Capabilities

### Modified Capabilities

- `home`: the amount of coffee.

## Impact

- App only. The recipe itself does not change, and the brew log holds the amounts that were used, as before.
