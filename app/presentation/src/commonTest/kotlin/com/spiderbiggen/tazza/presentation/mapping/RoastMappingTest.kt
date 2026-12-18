package com.spiderbiggen.tazza.presentation.mapping

import com.spiderbiggen.tazza.design.RoastTone
import com.spiderbiggen.tazza.domain.models.RoastLevel
import kotlin.test.Test
import kotlin.test.assertEquals

class RoastMappingTest {
    @Test
    fun `given every roast level when mapped then the order on the scale is kept`() {
        val mapped = RoastLevel.entries.map { it.toRoastTone() }

        assertEquals(RoastTone.entries, mapped)
    }
}
