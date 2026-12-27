package com.spiderbiggen.tazza.presentation.recipes

import com.spiderbiggen.tazza.presentation.SendStatus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapMethodFormUiStateTest {
    private val map = MapMethodFormUiState()

    @Test
    fun `given a method when it is not loaded or is sent then it cannot be changed`() {
        assertTrue(map(false, true, null, null, SendStatus.Idle).canEdit)
        assertFalse(map(false, false, null, null, SendStatus.Idle).canEdit)
        assertFalse(map(false, true, null, null, SendStatus.Sending).canEdit)
    }
}
