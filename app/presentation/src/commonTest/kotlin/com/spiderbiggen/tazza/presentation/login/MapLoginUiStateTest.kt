package com.spiderbiggen.tazza.presentation.login

import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapLoginUiStateTest {
    private val map = MapLoginUiState()

    @Test
    fun `given filled in fields when mapped then only an idle or failed login can be sent`() {
        assertTrue(map(true, SendStatus.Idle).canSubmit)
        assertTrue(map(true, SendStatus.Failed(ErrorMessage.Unavailable)).canSubmit)
        assertFalse(map(false, SendStatus.Idle).canSubmit)
        assertEquals(LoginUiState(isSubmitting = true), map(true, SendStatus.Sending))
        assertEquals(LoginUiState(isLoggedIn = true), map(true, SendStatus.Done))
    }
}
