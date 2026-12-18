package com.spiderbiggen.tazza.domain.models

import kotlin.test.Test
import kotlin.test.assertEquals

class RoastLevelTest {
    @Test
    fun `given the roast scale when listing levels then there are five from light to dark`() {
        assertEquals(
            listOf(
                RoastLevel.Light,
                RoastLevel.MediumLight,
                RoastLevel.Medium,
                RoastLevel.MediumDark,
                RoastLevel.Dark,
            ),
            RoastLevel.entries,
        )
    }
}
