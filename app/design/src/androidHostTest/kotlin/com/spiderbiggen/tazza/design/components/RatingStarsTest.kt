package com.spiderbiggen.tazza.design.components

import kotlin.test.Test
import kotlin.test.assertEquals

class RatingStarsTest {
    @Test
    fun `given a rating within range when clamping then it is unchanged`() {
        for (rating in 0..5) assertEquals(rating, clampRating(rating))
    }

    @Test
    fun `given a negative rating when clamping then it is zero`() {
        assertEquals(0, clampRating(-3))
    }

    @Test
    fun `given a rating above five when clamping then it is five`() {
        assertEquals(5, clampRating(9))
    }
}
