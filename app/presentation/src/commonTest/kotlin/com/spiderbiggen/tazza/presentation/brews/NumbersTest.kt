package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.DialRange
import kotlin.test.Test
import kotlin.test.assertEquals

class NumbersTest {
    @Test
    fun `given a point or a comma when parsed then both are decimals`() {
        val expected =
            mapOf("18" to 18.0, "18.5" to 18.5, "18,5" to 18.5, " 18. " to 18.0, ",5" to 0.5)
        expected.forEach { (text, number) -> assertEquals(number, parseNumber(text), text) }
    }

    @Test
    fun `given text that is not a plain number when parsed then it is null`() {
        listOf("", " ", ".", "-1", "1e3", "18d", "NaN", "1.2.3", "x").forEach {
            assertEquals(null, parseNumber(it), it)
        }
    }

    @Test
    fun `given zero when parsed as an amount then it is null`() {
        assertEquals(null, parseAmount("0"))
        assertEquals(0.1, parseAmount("0.1"))
    }

    @Test
    fun `given numbers when formatted then trailing zeros are left out`() {
        val expected =
            mapOf(14.0 to "14", 18.5 to "18.5", 7.25 to "7.25", 0.05 to "0.05", 0.1 + 0.2 to "0.3")
        expected.forEach { (number, text) -> assertEquals(text, formatNumber(number)) }
    }

    @Test
    fun `given dose and yield when formatted as a ratio then it has one decimal`() {
        assertEquals("1:2.0", formatRatio(18.0, 36.0))
        assertEquals("1:2.2", formatRatio(18.0, 40.0))
        assertEquals("1:0.5", formatRatio(18.0, 9.0))
    }

    @Test
    fun `given a step past an end when stepped then the value stays inside the range`() {
        val range = DialRange(1.0, 60.0, 1.0)
        assertEquals(15.0, 14.0.stepUp(range))
        assertEquals(13.0, 14.0.stepDown(range))
        assertEquals(60.0, 59.5.stepUp(range))
        assertEquals(1.0, 1.5.stepDown(range))
        assertEquals(60.0, 75.0.stepDown(range))
    }
}
