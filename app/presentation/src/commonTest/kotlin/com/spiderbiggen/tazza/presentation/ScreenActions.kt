package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent

/** Collects [flow] the way a shown screen does. Cancel the job to leave the screen. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.show(flow: Flow<*>): Job =
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }

/** The state that the screen shows once everything that can run now has run. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> TestScope.shown(state: StateFlow<T>): T {
    runCurrent()
    return state.value
}

/** Replaces the text the way typing does. Without a screen, nothing else announces the change. */
internal fun TextFieldState.type(text: String) {
    setTextAndPlaceCursorAtEnd(text)
    Snapshot.sendApplyNotifications()
}

/** Forgets what was kept, for a form that is opened anew. */
internal fun SavedStateHandle.clear() = keys().toList().forEach { remove<Any>(it) }
