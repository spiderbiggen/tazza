# Proposal

## Why

The four main screens replace each other at once, without anything that shows where the user went. The other animations run for a fixed time and feel flat next to the Material 3 expressive style of the owner's other app. Try-out builds on a phone showed that a slide with springs feels right.

## What Changes

- Home, Bags, Catalog and Gear slide in the order of the bar when the user chooses another one: sideways above the bar, up and down beside the rail. The bar and the rail stay where they are.
- Going back from Bags, Catalog or Gear to Home slides the same way, and the back gesture moves the page along with the finger.
- Screens that open and close on top of another use the same springs instead of a fixed 300 ms.
- The theme uses the expressive motion of Material 3, so its components move in the same style.
- navigation3 goes to 1.3.0-alpha01, because 1.2 plays the opening animation when the user swipes back before a screen has finished opening. Springs take longer to come to rest, so that happens easily. It needs Compose Multiplatform 1.14.0-alpha01 and compile SDK 37.2 in every module.

Out of scope:

- The transitions of the admin view, which has its own navigation.
- Fading, shrinking or bouncing of whole screens, and any other expressive component or shape.
- An animation when another bean or bag takes the place of the one beside the list.
- A setting to turn the animations off; the setting of Android for that keeps working.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `app-navigation`: "Moving between screens" no longer shows another main screen at once and says what happens when a move is interrupted; the new "Moving between main screens" slides them in the order of the bar. "Back from a main screen" does not change.

## Impact

- `app/gradle/libs.versions.toml` and the compile SDK of `data`, `design`, `domain` and `presentation`.
- `presentation`: `Transitions.kt`, `Navigator.kt`, `TwoPanes.kt`, `MainScreens.kt` and `App.kt`.
- `design`: the theme, which the admin view uses too.
- The admin view gets the newer Compose. Coil 3.7.0, which loads its photos, was built for an older version of the drawing library of Compose for the web, so its photos need a check.
- The API does not change.
