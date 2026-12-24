# Proposal

## Why

The app is made for a phone and a tablet, but a tablet shows the phone's layout with empty sides. The design asks for a rail on medium windows, and the list next to the detail on large ones.

## What Changes

- From 600 dp the main screens have a rail at the side instead of the bar at the bottom.
- From 840 dp the bags and the catalog keep their list on screen, with the chosen bag or bean next to it.

### Out of scope

- The admin view, where choosing a bean opens a form. A second choice would lose what was typed.
- Other layouts for Home, Gear, the forms and the timer.

## Capabilities

### Modified Capabilities

- `app-navigation`: the bar becomes a rail, and two panes are added.

## Impact

- App: `design` gets a rail, `presentation` a scene for two panes. No new dependencies.
