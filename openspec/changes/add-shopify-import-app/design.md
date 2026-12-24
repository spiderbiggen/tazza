# Design

## Context

The API has a preview that saves nothing and a commit of at most 50 beans, see the requirement "Shopify import" of `catalog`. The mockups have no screen for this.

## Decisions

### One screen

The address stays at the top and the products appear below it, so another collection of the shop can be read without going back.

### Nothing is chosen at first

A shop often sells more than the user has or wants. "Choose all" is there for a collection that fits in one import.

### Products that do not look like coffee are hidden

The guess can be wrong, so they can be shown.

### Longer time limits for imports only

The server may need a minute to download the photos, while the network library on Android gives up after ten seconds without a byte. The limit for imports is two minutes. When that is not enough the user can try again: the same beans are not added twice.

### Only the address survives the end of the process

The server keeps a preview for an hour, but reading the shop again is one tap and gives current products.
