package com.spiderbiggen.tazza.presentation.photos

import com.spiderbiggen.tazza.domain.models.ImageId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhotoFormTest {
    @Test
    fun `given a photo when it is removed and chosen again then it is not replaced`() {
        val old = PhotoForm("old")

        val removed = old.with(null)
        assertNull(removed.image)
        assertEquals(setOf("old"), removed.replaced)

        assertEquals(old, removed.with(ImageId("old")))
        assertEquals(old, old.with(ImageId("old")))
    }
}
