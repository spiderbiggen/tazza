package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Moves through the [backStack], of which the first screen always stays. A second tap while a
 * screen opens or closes must not count, so most moves name the screen they start from.
 */
internal class Navigator(private val backStack: MutableList<NavKey>) {
    val current: NavKey?
        get() = backStack.lastOrNull()

    fun goBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Closes [from]. */
    fun close(from: NavKey) {
        if (current == from) goBack()
    }

    /** Opens [to] on top of [from]. */
    fun open(from: NavKey, to: NavKey) {
        if (current == from) backStack.add(to)
    }

    /** Puts [to] in the place of [from], so going back does not lead to that. */
    fun replace(from: NavKey, to: NavKey) {
        if (current == from) backStack[backStack.lastIndex] = to
    }

    /**
     * Shows a main screen, as it was left when it is still there. Only the first stays below it.
     */
    fun showMain(screen: NavKey) {
        val index = backStack.indexOf(screen)
        val kept = if (index >= 0) index + 1 else 1
        while (backStack.size > kept) backStack.removeAt(backStack.lastIndex)
        if (index < 0) backStack.add(screen)
    }
}
