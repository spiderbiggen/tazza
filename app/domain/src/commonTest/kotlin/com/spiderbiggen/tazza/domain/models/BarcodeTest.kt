package com.spiderbiggen.tazza.domain.models

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BarcodeTest {
    @Test
    fun `given two texts when compared then only leading zeros and spaces are ignored`() {
        assertTrue(isSameBarcode("012345678905", "0012345678905"))
        assertTrue(isSameBarcode(" 8711234567890", "8711234567890 "))
        assertFalse(isSameBarcode("8711234567890", "871123456789"))
    }
}
