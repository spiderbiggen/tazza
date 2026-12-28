package com.spiderbiggen.tazza.presentation.recipes

import com.spiderbiggen.tazza.presentation.SendStatus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapMethodFormUiStateTest {
    private val map = MapMethodFormUiState()
    private val loaded = MethodForm("Moka pot", isStarted = true)

    @Test
    fun `given a method when it is not loaded or is sent then it cannot be changed`() {
        assertTrue(map(false, loaded, null, SendStatus.Idle).canEdit)
        assertFalse(map(false, MethodForm(), null, SendStatus.Idle).canEdit)
        assertFalse(map(false, loaded, null, SendStatus.Sending).canEdit)
    }
}
