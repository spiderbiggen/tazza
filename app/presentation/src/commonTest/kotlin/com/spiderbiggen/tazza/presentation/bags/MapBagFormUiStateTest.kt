package com.spiderbiggen.tazza.presentation.bags

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MapBagFormUiStateTest {
    private val map = MapBagFormUiState()
    private val form = BagForm("id", size = BAG_SIZES.first())

    private fun content(form: BagForm, status: SendStatus) =
        assertIs<BagFormUiState.Content>(
            map(true, LoadedBag(completeDetail, null).right(), form, sampleToday, status)
        )

    @Test
    fun `given each status when mapped then a sent bag cannot be changed`() {
        val idle = content(form, SendStatus.Idle)
        assertTrue(idle.canEdit && idle.canSave)
        listOf(SendStatus.Sending, SendStatus.Done, SendStatus.Deleted).forEach {
            val sent = content(form, it)
            assertFalse(sent.canEdit || sent.canSave)
        }
        assertFalse(content(form, SendStatus.Done).isDeleted)
        val deleted = content(form, SendStatus.Deleted)
        assertTrue(deleted.isDone && deleted.isDeleted)
    }

    @Test
    fun `given something that is gone when mapped then it says what`() {
        val gone = DomainError.NotFound.left()

        assertEquals(
            listOf(ErrorMessage.BeanNotFound, ErrorMessage.BagNotFound).map(BagFormUiState::Error),
            listOf(true, false).map { map(it, gone, form, sampleToday, SendStatus.Idle) },
        )
    }
}
