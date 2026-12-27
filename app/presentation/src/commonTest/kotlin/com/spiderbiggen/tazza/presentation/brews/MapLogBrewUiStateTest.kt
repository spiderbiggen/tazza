package com.spiderbiggen.tazza.presentation.brews

import arrow.core.right
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.preview.sampleForm
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MapLogBrewUiStateTest {
    private val map = MapLogBrewUiState()
    private val loaded = LoadedStart(sampleStart).right()

    private fun content(status: SendStatus) =
        assertIs<LogBrewUiState.Content>(map(false, loaded, sampleForm, status))

    @Test
    fun `given each status when mapped then a sent brew cannot be changed`() {
        val idle = content(SendStatus.Idle)
        assertTrue(idle.canEdit && idle.canSave)
        listOf(SendStatus.Sending, SendStatus.Done, SendStatus.Deleted).forEach {
            val sent = content(it)
            assertFalse(sent.canEdit || sent.canSave)
        }
        val deleted = content(SendStatus.Deleted)
        assertTrue(deleted.isDone && deleted.isDeleted)
    }

    @Test
    fun `given a brew that is gone when mapped then it says so`() {
        assertEquals(
            LogBrewUiState.Error(ErrorMessage.BrewNotFound),
            map(true, LoadedStart(null).right(), sampleForm, SendStatus.Idle),
        )
    }
}
