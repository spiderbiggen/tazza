package com.spiderbiggen.tazza.presentation.offline

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.OfflineEdits
import com.spiderbiggen.tazza.domain.repositories.NoOfflineEdits
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import kotlin.test.Test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class OfflineNoticeTest {
    private val offline =
        object : OfflineEditsRepository by NoOfflineEdits {
            override val edits = MutableStateFlow(OfflineEdits(waiting = 2, refused = 1))

            override suspend fun forgetRefused() = edits.update { it.copy(refused = 0) }
        }

    @Test
    fun `given waiting and refused edits when the notice is closed then the waiting ones stay`() =
        runComposeUiTest {
            val viewModel = OfflineNoticeViewModel(offline)
            setContent { TazzaTheme { OfflineNotice(viewModel) } }
            val waiting = "2 changes will be sent when the server can be reached"
            val refused = "The server did not accept 1 earlier change"
            onNodeWithText(waiting).assertIsDisplayed()
            onNodeWithText(refused).assertIsDisplayed()

            onNodeWithText("OK").performClick()

            onNodeWithText(refused).assertDoesNotExist()
            onNodeWithText(waiting).assertIsDisplayed()

            offline.edits.value = OfflineEdits()
            waitForIdle()
            onNodeWithText(waiting).assertDoesNotExist()
        }
}
