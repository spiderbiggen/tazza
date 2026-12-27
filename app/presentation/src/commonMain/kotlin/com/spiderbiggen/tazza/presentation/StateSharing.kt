package com.spiderbiggen.tazza.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
