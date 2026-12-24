package com.spiderbiggen.tazza.presentation.timer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.presentation.preview.sampleSetup
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class TimerScreenTest {
    private val calls = mutableListOf<String>()
    private var state by mutableStateOf(TimerState())

    private fun ComposeUiTest.show(setup: TimerSetup = sampleSetup) = setContent {
        val actions =
            TimerActions(
                onToggle = { calls += "toggle" },
                onReset = { calls += "reset" },
                onLog = { calls += "log" },
                onBack = { calls += "back" },
            )
        TazzaTheme { TimerScreen(setup, state, actions) }
    }

    @Test
    fun `given a new timer when shown then the first step is ready`() = runComposeUiTest {
        show()
        onNode(hasText("Pink Bourbon") and hasText("Pour-over \u00B7 15 g \u00B7 Grind 42"))
            .assertIsDisplayed()
        onNodeWithText("0:00").assertIsDisplayed()
        onNodeWithText("of 2:45").assertIsDisplayed()
        onNodeWithText("Pour to 45 g").assertIsDisplayed()
        onNodeWithText("Reset").assertDoesNotExist()
        onNodeWithText("Log this brew").assertDoesNotExist()

        onNodeWithText("Start").assertHeightIsAtLeast(64.dp).performClick()
        onNodeWithContentDescription("Go back").performClick()

        assertEquals(listOf("toggle", "back"), calls)
    }

    @Test
    fun `given a running timer when time passes then the step follows`() = runComposeUiTest {
        state = TimerState(45.9, isRunning = true)
        show()
        onNodeWithText("0:45").assertIsDisplayed()
        onNodeWithText("Pour to 150 g").assertIsDisplayed()
        onNodeWithText("Next: Pour at 1:25").assertIsDisplayed()
        onNodeWithText("Scale 86 g of 250 g").assertIsDisplayed()
        onNode(hasText("Bloom") and hasContentDescription("Done")).assertExists()
        onNode(hasText("0:40", substring = true) and hasContentDescription("Now")).assertExists()

        state = TimerState(140.0, isRunning = true)
        onNodeWithText("Next", substring = true).assertDoesNotExist()
        onNodeWithText("Log this brew").assertDoesNotExist()
        onNodeWithText("Pause").performClick()
        onNodeWithText("Reset").assertHeightIsAtLeast(64.dp).performClick()

        assertEquals(listOf("toggle", "reset"), calls)
    }

    @Test
    fun `given a paused timer or one past the recipe when shown then it can be logged`() =
        runComposeUiTest {
            state = TimerState(20.0)
            show()
            onNodeWithText("Resume").assertIsDisplayed()
            onNodeWithText("Log this brew").assertHeightIsAtLeast(64.dp).performClick()

            state = TimerState(170.0, isRunning = true)
            onNodeWithText("2:50").assertIsDisplayed()
            onNodeWithText("Pause").assertIsDisplayed()
            onNodeWithText("Log this brew").performClick()

            assertEquals(listOf("log", "log"), calls)
        }

    @Test
    fun `given a recipe without steps or time when shown then there is only the time`() =
        runComposeUiTest {
            state = TimerState(10.0, isRunning = true)
            show(sampleSetup.copy(steps = emptyList(), timeS = null))

            onNodeWithText("0:10").assertIsDisplayed()
            onNodeWithText("of ", substring = true).assertDoesNotExist()
            onNodeWithText("Bloom").assertDoesNotExist()
        }

    @Test
    fun `given each kind of step when shown then it has its name and goal`() = runComposeUiTest {
        val expected =
            mapOf(
                TimerStep(StepType.PreInfuse, 0.0) to "Pre-infuse",
                TimerStep(StepType.Extract, 0.0, 8.0) to "Until 8 g",
                TimerStep(StepType.Stop, 0.0, 36.0) to "Stop at 36 g",
                TimerStep(StepType.Stir, 0.0) to "Stir",
                TimerStep(StepType.Press, 0.0) to "Press",
                TimerStep(StepType.Wait, 0.0) to "Wait",
            )
        var step by mutableStateOf(expected.keys.first())
        setContent { TazzaTheme { CurrentStep(listOf(step), 0.0, 36.0) } }
        expected.forEach { (next, text) ->
            step = next
            onNodeWithText(text).assertIsDisplayed()
        }
    }
}
