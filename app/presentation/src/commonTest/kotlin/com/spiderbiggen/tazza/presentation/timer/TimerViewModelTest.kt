package com.spiderbiggen.tazza.presentation.timer

import androidx.lifecycle.SavedStateHandle
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest {
    private val savedState = SavedStateHandle()

    private fun TestScope.viewModel() =
        TimerViewModel(savedState, MapTimerState()) { Instant.fromEpochMilliseconds(currentTime) }
            .also { show(it.state) }

    private fun TestScope.wait(seconds: Int) {
        advanceTimeBy(seconds.seconds)
        runCurrent()
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a new timer when started, paused and resumed then only the run time counts`() =
        runTest {
            val viewModel = viewModel()
            wait(5)
            assertEquals(TimerState(), viewModel.state.value)

            viewModel.toggle()
            wait(40)
            assertEquals(TimerState(40.0, isRunning = true), viewModel.state.value)
            viewModel.toggle()
            wait(60)
            assertEquals(TimerState(40.0), viewModel.state.value)
            viewModel.toggle()
            wait(2)
            assertEquals(TimerState(42.0, isRunning = true), viewModel.state.value)

            viewModel.reset()
            wait(3)
            assertEquals(TimerState(), viewModel.state.value)
        }

    @Test
    fun `given a running timer when the app was ended then it has gone on`() = runTest {
        viewModel().toggle()
        wait(30)

        advanceTimeBy(20.seconds)
        val restored = viewModel()
        runCurrent()

        assertEquals(TimerState(50.0, isRunning = true), restored.state.value)
        // Also the first one still ticks.
        restored.reset()
    }

    @Test
    fun `given a running timer when finished then it is paused at whole seconds`() = runTest {
        val viewModel = viewModel()
        viewModel.toggle()
        advanceTimeBy(172_700.milliseconds)

        assertEquals(172.0, viewModel.finish())
        wait(5)

        assertEquals(TimerState(172.7), viewModel.state.value)
    }

    @Test
    fun `given the clock is set back when asked then the time does not go below the pause`() =
        runTest {
            var now = Instant.fromEpochSeconds(1000)
            val viewModel = TimerViewModel(savedState, MapTimerState()) { now }
            viewModel.toggle()
            now -= 100.seconds

            assertEquals(0.0, viewModel.finish())
        }
}
