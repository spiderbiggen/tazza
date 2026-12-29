package com.spiderbiggen.tazza.presentation.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey

/**
 * Moves through the [backStack], of which the first screen always stays. A second tap while a
 * screen opens or closes must not count, so most moves name the screen they start from.
 */
internal class Navigator(private val backStack: MutableList<NavKey>) {
    /** True while a list is shown next to its detail, so both can be used. */
    var hasTwoPanes = false

    val current: NavKey?
        get() = backStack.lastOrNull()

    /** The screen that fills the window: [current], or the list when that is a detail beside it. */
    val shown: NavKey?
        get() = shownWith(backStack.lastIndex)

    private fun shownWith(last: Int): NavKey? {
        val screen = backStack.getOrNull(last)
        val below = backStack.getOrNull(last - 1)
        return if (hasTwoPanes && screen.isDetailOf(below)) below else screen
    }

    /** What was [shown] before the last move. */
    private var previous by mutableStateOf<NavKey?>(null)

    /**
     * The screen that takes the place of [screen], or that it takes the place of. The back gesture
     * shows what is below before anything has changed here. That can be [screen] itself, when only
     * the detail beside it closes.
     */
    fun otherSideOf(screen: NavKey, isGesture: Boolean): NavKey? =
        when {
            screen != shown -> shown
            isGesture -> shownWith(backStack.lastIndex - 1)
            else -> previous
        }

    private inline fun move(change: () -> Unit) {
        val before = shown
        change()
        if (shown != before) previous = before
    }

    fun goBack() = move { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    /** Closes [from]. */
    fun close(from: NavKey) {
        if (current == from) goBack()
    }

    /**
     * Opens [to] on top of [from]. With two panes [from] can also be the list next to the current
     * detail: another detail then takes the place of that one, and anything else covers both.
     */
    fun open(from: NavKey, to: NavKey) = move {
        val isBesideCurrent =
            hasTwoPanes &&
                current.isDetailOf(from) &&
                backStack.getOrNull(backStack.lastIndex - 1) == from
        when {
            current == from -> backStack.add(to)
            isBesideCurrent && to.isDetailOf(from) -> backStack[backStack.lastIndex] = to
            isBesideCurrent -> backStack.add(to)
        }
    }

    /** Puts [to] in the place of [from], so going back does not lead to that. */
    fun replace(from: NavKey, to: NavKey) = move {
        if (current == from) backStack[backStack.lastIndex] = to
    }

    /**
     * Shows a main screen, as it was left when it is still there. Only the first stays below it.
     */
    fun showMain(screen: NavKey) = move {
        val index = backStack.indexOf(screen)
        val kept = if (index >= 0) index + 1 else 1
        while (backStack.size > kept) backStack.removeAt(backStack.lastIndex)
        if (index < 0) backStack.add(screen)
    }
}
