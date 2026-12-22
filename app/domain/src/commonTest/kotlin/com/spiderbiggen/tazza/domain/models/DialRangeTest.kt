package com.spiderbiggen.tazza.domain.models

import kotlin.test.Test
import kotlin.test.assertEquals

class DialRangeTest {
    @Test
    fun `given a step past an end when stepped then the value stays inside the range`() {
        val range = DialRange(1.0, 60.0, 1.0)
        assertEquals(15.0, range.stepUp(14.0))
        assertEquals(13.0, range.stepDown(14.0))
        assertEquals(60.0, range.stepUp(59.5))
        assertEquals(1.0, range.stepDown(1.5))
        assertEquals(60.0, range.stepDown(75.0))
    }
}
