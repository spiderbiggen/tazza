package com.spiderbiggen.tazza.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ColorTest {
    @Test
    fun `given any brew accent when building a colour scheme then primary stays crema`() {
        for (dark in listOf(true, false)) {
            for (accent in BrewAccent.entries) {
                assertEquals(accent(Crema, dark), tazzaColorScheme(dark, accent).primary)
            }
        }
    }

    @Test
    fun `given a brew accent when building a colour scheme then tertiary follows the accent`() {
        for (dark in listOf(true, false)) {
            for (accent in BrewAccent.entries) {
                assertEquals(accent(accent.raw, dark), tazzaColorScheme(dark, accent).tertiary)
            }
            val tertiaries = BrewAccent.entries.map { tazzaColorScheme(dark, it).tertiary }
            assertEquals(BrewAccent.entries.size, tertiaries.toSet().size)
        }
    }

    @Test
    fun `given the dark theme when mixing an accent then the raw colour is kept`() {
        assertEquals(BrewAccent.Amber.raw, accent(BrewAccent.Amber.raw, dark = true))
    }

    @Test
    fun `given the light theme when mixing an accent then it moves toward espresso brown and differs from dark`() {
        val raw = BrewAccent.Orange.raw
        val light = accent(raw, dark = false)
        assertNotEquals(raw, light)
        assertTrue(light.red < raw.red && light.green < raw.green && light.blue < raw.blue)
    }

    @Test
    fun `given the roast scale when reading extra colours then there is one colour per step`() {
        assertEquals(5, ROAST_STEPS)
        assertEquals(ROAST_STEPS, extraColors(dark = true).roast.size)
        assertEquals(ROAST_STEPS, extraColors(dark = false).roast.size)
    }

    @Test
    fun `given a roast step beyond the scale when clamping then it stays within the first and last step`() {
        assertEquals(0, clampRoastStep(-2))
        assertEquals(0, clampRoastStep(0))
        assertEquals(4, clampRoastStep(4))
        assertEquals(4, clampRoastStep(7))
    }

    @Test
    fun `given each theme when reading roast colours then light and dark themes differ`() {
        assertNotEquals(extraColors(dark = true).roast, extraColors(dark = false).roast)
    }
}
