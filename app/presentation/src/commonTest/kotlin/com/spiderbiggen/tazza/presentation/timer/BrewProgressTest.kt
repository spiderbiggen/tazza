package com.spiderbiggen.tazza.presentation.timer

import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.presentation.preview.sampleSetup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BrewProgressTest {
    @Test
    fun `given a time when asked then the last step that started is the current one`() {
        val expected = mapOf(0.0 to 0, 39.9 to 0, 40.0 to 1, 85.0 to 2, 500.0 to 3)
        expected.forEach { (time, index) ->
            assertEquals(index, sampleSetup.steps.currentIndex(time), "$time")
        }
        assertEquals(-1, sampleSetup.steps.drop(1).currentIndex(10.0))
        assertEquals(-1, emptyList<TimerStep>().currentIndex(10.0))
    }

    @Test
    fun `given a time when the weight is asked then it rises in the first seconds of a step`() {
        val expected =
            mapOf(0.0 to 0.0, 7.5 to 22.5, 15.0 to 45.0, 39.0 to 45.0, 47.5 to 97.5, 140.0 to 250.0)
        expected.forEach { (time, weight) ->
            assertEquals(weight, sampleSetup.steps.weightAt(time), "$time")
        }
    }

    @Test
    fun `given a short step when the weight is asked then it is reached before the next`() {
        val steps =
            listOf(
                TimerStep(StepType.PreInfuse, 0.0),
                TimerStep(StepType.Extract, 6.0, 8.0),
                TimerStep(StepType.Stop, 10.0, 36.0),
            )

        assertNull(steps.weightAt(3.0))
        assertEquals(4.0, steps.weightAt(8.0))
        assertEquals(8.0, steps.weightAt(10.0))
        assertEquals(36.0, steps.weightAt(25.0))
    }
}
