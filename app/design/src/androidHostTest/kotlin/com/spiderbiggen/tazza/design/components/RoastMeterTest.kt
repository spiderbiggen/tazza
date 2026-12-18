package com.spiderbiggen.tazza.design.components

import com.spiderbiggen.tazza.design.RoastShade
import kotlin.test.Test
import kotlin.test.assertEquals

class RoastMeterTest {
    @Test
    fun `given each roast shade when counting filled segments then lighter roasts fill fewer`() {
        val filled =
            RoastShade.entries.map { shade ->
                (0 until ROAST_SEGMENTS).count { isSegmentFilled(it, shade) }
            }

        assertEquals(listOf(1, 2, 3, 4, 5), filled)
    }

    @Test
    fun `given the meter when counting segments then there is one per roast shade`() {
        assertEquals(RoastShade.entries.size, ROAST_SEGMENTS)
    }
}
