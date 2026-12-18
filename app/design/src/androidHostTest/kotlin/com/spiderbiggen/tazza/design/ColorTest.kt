package com.spiderbiggen.tazza.design

import com.spiderbiggen.tazza.domain.models.RoastLevel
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
    fun `given the roast scale when reading extra colours then there is one colour per level`() {
        for (dark in listOf(true, false)) {
            assertEquals(RoastLevel.entries.toSet(), extraColors(dark).roast.keys)
            assertEquals(RoastLevel.entries.size, extraColors(dark).roast.values.toSet().size)
        }
    }

    @Test
    fun `given each theme when reading roast colours then light and dark themes differ`() {
        assertNotEquals(extraColors(dark = true).roast, extraColors(dark = false).roast)
    }
}
