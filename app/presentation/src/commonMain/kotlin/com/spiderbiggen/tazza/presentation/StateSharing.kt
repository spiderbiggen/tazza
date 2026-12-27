package com.spiderbiggen.tazza.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** How long state stays collected without a screen, so a rotation does not load it again. */
internal const val STOP_TIMEOUT_MILLIS = 500L

/**
 * Shares this flow as the state of a screen, which is [initial] at first. It is collected while the
 * screen is shown and [STOP_TIMEOUT_MILLIS] after it, so a return within that time does not start
 * it again.
 */
internal fun <T> Flow<T>.stateWhileSubscribed(scope: CoroutineScope, initial: T): StateFlow<T> =
    stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

/**
 * The state of a screen, which is what [current] makes of the values that the [sources] have now.
 * It is shared like [stateWhileSubscribed], and [onShown] runs each time the collection starts. The
 * view model itself uses [current], because the shared state only follows while the screen is
 * shown.
 */
internal fun <T> ViewModel.stateFrom(
    vararg sources: Flow<*>,
    onShown: () -> Unit = {},
    current: () -> T,
): StateFlow<T> =
    combine(sources.asList()) { current() }
        .onStart { onShown() }
        .stateWhileSubscribed(viewModelScope, current())
