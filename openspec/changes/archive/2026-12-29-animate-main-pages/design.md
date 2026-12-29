# Design

## Context

The bar and rail are part of each main screen (`WithMainBar`), so that a list keeps its size and place while another screen moves over it. `NavDisplay` animates whole entries, so a slide in its `transitionSpec` would move the bar as well. Main screens therefore turn its transitions off (`mainScreen()`).

What was measured in the try-out builds, with a back swipe during the opening animation:

| Build | Direction |
|---|---|
| navigation3 1.2.0, fixed 300 ms | right (already at rest when swiped) |
| navigation3 1.2.0 and 1.2.2, springs | wrong |
| navigation3 1.2.0, springs, swiped after coming to rest | right |
| navigation3 1.3.0-alpha01, springs | right |

## Goals / Non-Goals

**Goals:**
- The direction of a move follows from the navigation state, so it can be tested without a screen.
- No workaround for `NavDisplay` in our own code.

**Non-Goals:**
- Moving the bar out of the screens. That would undo the reason above and change the insets of every main screen.

## Decisions

**Move the content inside the main screen, not the entry.** `NavDisplay` keeps showing main screens "at once", and the content below or beside the bar gets its own offset (`mainMotion`). The offset is an `Animatable`, so an interrupted move goes on from where it is. An animation on the transition of the entry (`LocalNavAnimatedContentScope`) runs next to it, only so that `NavDisplay` keeps both entries until they have moved. The content is clipped to its box, and the background of the `Scaffold` is transparent so the other page is visible beside it. The alternative, a shared element for the bar, lets the bar stay with less code of our own, but was not tried and loses the animation of the marked item.

**The detail beside a list moves by itself.** It is a separate entry next to the list, so it is outside the content of the main screen. `TwoPaneScene` gives it the same offset, which is the same distance because both are as high as the window.

**The gesture on a main screen reads the progress of the finger itself.** navigation3 1.3 no longer runs the transition along with the gesture: it only shifts whole entries, which would take the bar along, and the transition starts when the user lets go. `mainScreen()` therefore also turns off `predictivePopTransitionSpec`, and `mainMotion` follows the progress of the `NavigationEventDispatcher` and springs on from there. No other screen handles the back gesture in this window, so any progress is that of the navigation.

**The direction comes from the `Navigator`.** A page needs to know which page is on the other side:

- after a move: the current screen for the page that leaves, and the screen that was shown before for the page that comes;
- during the gesture, when the stack has not changed yet: the one below for the page that leaves, and the current screen for the page that comes. When the gesture only closes the detail beside a list, that is the list itself, and nothing moves.

`Navigator` remembers the screen that was shown before the last move. With two panes a detail counts as its list, because they are one page. When the other side is not a main screen, for example a bean that closes, the content does not move. A pure function gives 1, -1 or 0 from the order in `MainScreen`. The try-out used a global variable that was set on a tap; that misses the back button and the gesture.

**The marked item follows the current screen**, not the screen the bar belongs to, so both bars show the same during the move. During the gesture it stays on the current screen until the user lets go.

**Springs from the theme.** `TazzaTheme` uses `MaterialExpressiveTheme` and both kinds of moves use `motionScheme.defaultSpatialSpec()`. The back gesture on an opened screen keeps its linear 300 ms, as its progress is the finger.

**Versions.** The JetBrains build of navigation3 is needed for the admin view; its newest is 1.3.0-alpha01, while manhwa-reader uses the androidx build at alpha07. It brings Compose animation 1.14.0-alpha01, so the whole of Compose goes to that version; with only navigation3 updated, the build warns that the versions do not match. The alternative was to stay on 1.2 and choose the closing animation ourselves when the target was below the current screen. That worked too, but the owner prefers the alpha, as in manhwa-reader.

## Risks / Trade-offs

- [Alpha versions in a release] → the full test suite passes with them; the check on a device covers the moves in the spec. Going back means restoring two versions and adding the workaround above.
- [Coil 3.7.0 was built for skiko 0.156.1 and gets 0.158.0 in the browser; the build warns about it] → check photos in the admin view before merging, and update Coil when it has a release for it. If they fail, stop and ask, as there is no other version to go to.
- [A spring can go past its end, which shows a strip of background beside the page] → the content and the background have the same colour; look at it at a slow speed on a device.
- [Fast taps change the direction halfway] → the offset starts from where it is; covered by a check on the device.

## Migration Plan

One pull request with the version update as its own commit, so that it can be tried and reverted apart from the animation. Nothing is stored, so there is nothing to migrate.
