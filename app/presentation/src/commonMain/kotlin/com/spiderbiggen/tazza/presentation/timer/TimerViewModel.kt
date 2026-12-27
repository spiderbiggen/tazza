package com.spiderbiggen.tazza.presentation.timer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.store
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.serialization.Serializable

/** The time on the timer. */
internal data class TimerState(val elapsedS: Double = 0.0, val isRunning: Boolean = false)

/** The [beforeS] seconds until the last pause, and since when it runs again, if it does. */
@Serializable
private data class TimerRun(val beforeS: Double = 0.0, val since: Instant? = null) {
    // The clock of the device can be set back meanwhile.
    fun elapsedAt(now: Instant): Double =
        beforeS +
            (since?.let { (now - it).toDouble(DurationUnit.SECONDS) } ?: 0.0).coerceAtLeast(0.0)
}

/**
 * Keeps the time from the moment the timer was started, which is saved. So it is right also after
 * the app was in the background or was ended.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TimerViewModel(
    private val savedState: SavedStateHandle,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val run = MutableStateFlow(savedState.load<TimerRun>(RUN) ?: TimerRun())

    val state: StateFlow<TimerState> =
        run.transformLatest { run ->
                emit(run.toState())
                while (run.since != null) {
                    delay(TICK_MS)
                    emit(run.toState())
                }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                run.value.toState(),
            )

    /** Starts, pauses or resumes. */
    fun toggle() {
        val run = run.value
        val time = now()
        store(TimerRun(run.elapsedAt(time), since = if (run.since == null) time else null))
    }

    fun reset() = store(TimerRun())

    /** Pauses, and gives the time in whole seconds. */
    fun finish(): Double {
        val elapsed = run.value.elapsedAt(now())
        store(TimerRun(elapsed))
        return elapsed.toLong().toDouble()
    }

    private fun TimerRun.toState() = TimerState(elapsedAt(now()), since != null)

    private fun store(value: TimerRun) {
        savedState.store(RUN, value)
        run.value = value
    }

    private companion object {
        const val RUN = "run"
        const val TICK_MS = 100L
    }
}
