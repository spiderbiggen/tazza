package com.spiderbiggen.tazza.presentation.mapping

import com.spiderbiggen.tazza.design.RoastShade
import com.spiderbiggen.tazza.domain.models.RoastLevel
import kotlin.test.Test
import kotlin.test.assertEquals

class RoastShadeMappingTest {
    @Test
    fun `given every roast level when mapped then the order on the scale is kept`() {
        val mapped = RoastLevel.entries.map { it.toRoastShade() }

        assertEquals(RoastShade.entries, mapped)
    }
}
