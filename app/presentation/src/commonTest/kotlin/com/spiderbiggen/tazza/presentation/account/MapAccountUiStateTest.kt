package com.spiderbiggen.tazza.presentation.account

import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapAccountUiStateTest {
    private val map = MapAccountUiState()

    @Test
    fun `given each export when mapped then only a running one blocks the next`() {
        val running = map("barista", 0, ExportStatus.Running(ExportKind.Photos), null)
        assertEquals(ExportKind.Photos, running.exporting)
        assertFalse(running.isIdle)

        val saved = map("barista", 0, ExportStatus.Saved(ExportKind.Photos), null)
        assertEquals(ExportKind.Photos, saved.saved)
        assertTrue(saved.isIdle)

        val failed = map("barista", 0, ExportStatus.Failed(ErrorMessage.FileNotSaved), null)
        assertEquals(ErrorMessage.FileNotSaved, failed.exportError)
        assertTrue(failed.isIdle)
    }

    @Test
    fun `given each logout when mapped then only a failed one can be tried again`() {
        val idle = Logout.entries.filter { map(null, 0, ExportStatus.Idle, it).isIdle }

        assertEquals(listOf(Logout.Failed), idle)
    }
}
