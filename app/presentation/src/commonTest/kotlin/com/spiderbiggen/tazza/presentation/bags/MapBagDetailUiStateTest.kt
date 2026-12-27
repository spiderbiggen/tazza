package com.spiderbiggen.tazza.presentation.bags

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.preview.openDetail
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import kotlin.test.Test
import kotlin.test.assertEquals

class MapBagDetailUiStateTest {
    private val map = MapBagDetailUiState()

    @Test
    fun `given a bag when a change runs then no other can be started`() {
        val loaded = openDetail.right()

        assertEquals(
            BagDetailUiState.Content(openDetail, sampleToday, canChange = false),
            map(loaded, sampleToday, SendStatus.Sending),
        )
        assertEquals(
            BagDetailUiState.Content(openDetail, sampleToday, changeError = ErrorMessage.Unknown),
            map(loaded, sampleToday, SendStatus.Failed(ErrorMessage.Unknown)),
        )
    }

    @Test
    fun `given no bag when mapped then it loads or says why not`() {
        assertEquals(BagDetailUiState.Loading, map(null, sampleToday, SendStatus.Idle))
        assertEquals(
            BagDetailUiState.Error(ErrorMessage.BagNotFound),
            map(DomainError.NotFound.left(), sampleToday, SendStatus.Idle),
        )
    }
}
