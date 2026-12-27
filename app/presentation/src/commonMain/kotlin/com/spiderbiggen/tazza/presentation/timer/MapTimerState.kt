package com.spiderbiggen.tazza.presentation.timer

import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/** The [beforeS] seconds until the last pause, and since when it runs again, if it does. */
@Serializable
internal data class TimerRun(val beforeS: Double = 0.0, val since: Instant? = null) {
    // The clock of the device can be set back meanwhile.
    fun elapsedAt(now: Instant): Double =
        beforeS +
            (since?.let { (now - it).toDouble(DurationUnit.SECONDS) } ?: 0.0).coerceAtLeast(0.0)
}

/** Works out what is on the timer at a moment of the [run][TimerRun]. */
internal class MapTimerState {
    operator fun invoke(run: TimerRun, now: Instant): TimerState =
        TimerState(run.elapsedAt(now), isRunning = run.since != null)
}
