# Tazza design

Visual design for the app: tokens, components and clickable phone mockups. `mockups.html` is a self-contained page; open it in a browser (toolbar: theme, accent mode, timer speed). It is a reference, not production code. Compose code follows these tokens and Material 3 roles.

## Principles

- Material 3, dark first, with a light theme. Warm brown neutrals so surfaces never read grey or blue.
- Tonal depth, no borders on cards. Outlines only on text fields and the ghost button.
- Selected chips and the nav indicator are solid accent colour, with a check on chips.
- Never rely on colour alone: roast level is a five-segment meter, bag state is a text pill.

## Accent (hybrid)

One crema accent for app chrome (`primary`). The brew context (recipe card, start button, timer ring, rating stars, taste chips, grind nudge) takes `tertiary` from a brew accent the caller picks (a presentation-layer mapping from the brew method; the design module knows no domain models). Roast level is data, not a theme.

| Accent | Raw | | Roast step | Raw |
| --- | --- | --- | --- | --- |
| Amber (pour-over) | `#E3B25A` | | 0 light | `#E4BE72` |
| Orange (espresso) | `#D9824A` | | 1 | `#D6A05C` |
| Rose (AeroPress) | `#D4796B` | | 2 medium | `#C48650` |
| Sage (French press) | `#9DB07A` | | 3 | `#B07049` |
| Crema (chrome) | `#E0A265` | | 4 dark | `#9A5E45` |

In the light theme every accent is mixed toward `#2A1608` (58% accent) so text and fills keep contrast. Text on an accent is `onPrimary`: `#2B1708` in dark, `#FFF8F0` in light.

## Colour roles

| Role | Dark | Light |
| --- | --- | --- |
| surface | `#16100D` | `#FBF5EE` |
| surfaceContainerLow (cards, nav bar, sheets) | `#1F1814` | `#F5ECE1` |
| surfaceContainer (raised cards) | `#2A211B` | `#EDE1D2` |
| surfaceContainerHighest (chips, search, tracks) | `#352A22` | `#E3D4C2` |
| onSurface | `#F2E7DB` | `#2A1E16` |
| onSurfaceVariant | `#B8A797` | `#6B5848` |
| outline | `#4A3C32` | `#D6C6B4` |
| success / warning / error | `#7FBF8A` / `#E0B15A` / `#E5806E` | `#3F7A4B` / `#9A6414` / `#B3412F` |

## Type, shape, spacing

- Fredoka for display, headline, title and the timer; Nunito for body, label and data values (dose, water, temperature, grind). Timer digits sit in fixed-width cells. Both are bundled in the app as variable fonts under the SIL Open Font License (`app/design/src/commonMain/composeResources/font`, licences next to them).
- Shapes: 4 / 8 / 12 / 16 / 28 dp and full. Chips and tags 8, cards, fields and thumbnails 12, bottom sheets 28, buttons and search bar full.
- Spacing: 4, 8, 12, 16, 24, 32, 48 dp. Touch targets 48 dp, timer controls 64 dp.
- Window sizes: compact (under 600 dp) bottom bar; medium rail; expanded (840 dp and up) list and detail side by side. Only the phone layout is mocked.

## Components worth knowing

- Cards are filled tonal surfaces. The grind nudge keeps a curved accent line along its left edge.
- Text field: outlined, 12 dp, label sits on the border, border, label and caret turn crema on focus.
- Stepper: minus and plus on one pill around a value that can also be typed. The buttons have no circles of their own, unlike in the mockups.
- Bean thumbnail: bean glyph on a tint of the roast colour. A bean's single optional photo replaces it. Roasters take one optional logo.
- Catalog: type chips, headings only under All, and a second row of bean filters (roast, origin, process, flavour, in my bags). Scan icons sit in the search bar and the barcode field.
- Bags: Open (one row per bag) and Finished (one row per bean, expands to bags).

## Not decided or not drawn

Tablet layouts, where roaster logos show, price on a bag, a date picker for the roast date, onboarding, settings, admin view.
