package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.finishedBag
import com.spiderbiggen.tazza.presentation.preview.openBag
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BagFormScreenTest {
    private var form by mutableStateOf(BagForm("id"))
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(stored: Bag? = null, saveError: ErrorMessage? = null) =
        setContent {
            val state =
                BagFormUiState.Content(
                    completeDetail,
                    stored,
                    sampleToday,
                    form,
                    canSave = form.canSave,
                    saveError = saveError,
                )
            val actions =
                BagFormActions(
                    onEdit = { form = it(form) },
                    onSave = { calls += "save" },
                    onDelete = { calls += "delete" },
                    onLogin = { calls += "login" },
                )
            TazzaTheme { BagFormScreen(state, remember { BagFormTexts() }, actions) }
        }

    @Test
    fun `given a new bag when a common date is tapped twice then it is chosen and then none`() =
        runComposeUiTest {
            show()
            onNodeWithText("Add bag").assertIsDisplayed()
            onNodeWithText("Kiln & Co \u00B7 Colombia").assertIsDisplayed()

            onNodeWithText("Yesterday").performClick().assertIsSelected()
            assertEquals(LocalDate(2026, 12, 23), form.roastedOn)
            onNodeWithText("Roasted 23 Dec 2026").assertIsDisplayed()
            onNodeWithText("Resting. At its best from 30 Dec 2026.").assertIsDisplayed()

            onNodeWithText("Yesterday").performClick()
            assertNull(form.roastedOn)
        }

    @Test
    fun `given dates further back when shown then the form says what they mean`() =
        runComposeUiTest {
            show()
            onNodeWithText("A week ago").performClick()
            onNodeWithText("In its peak window until 14 Jan 2027.").assertIsDisplayed()

            form = form.copy(roastedOn = LocalDate(2026, 11, 1))

            onNodeWithText("Past its usual peak.").assertIsDisplayed()
            onNodeWithText("Pick date").assertIsSelected()
        }

    @Test
    fun `given the calendar when a day is confirmed or cancelled then only the first counts`() =
        runComposeUiTest {
            form = form.copy(roastedOn = LocalDate(2026, 11, 1))
            show()
            onNodeWithText("Pick date").performClick()
            onNodeWithText("November 5", substring = true).performClick()
            onNodeWithText("OK").performClick()
            assertEquals(LocalDate(2026, 11, 5), form.roastedOn)

            onNodeWithText("Pick date").performClick()
            onNodeWithText("November 6", substring = true).performClick()
            onNodeWithText("Cancel").performClick()
            assertEquals(LocalDate(2026, 11, 5), form.roastedOn)
        }

    @Test
    fun `given sizes when a common one is chosen after another then the field is gone`() =
        runComposeUiTest {
            show()
            onNodeWithText("Save").assertIsEnabled()

            onNodeWithText("Other").performClick()
            onNode(hasText("Bag size") and hasSetTextAction()).assertIsDisplayed()
            onNodeWithText("Save").assertIsNotEnabled()

            onNodeWithText("340 g").performClick().assertIsSelected()
            onNode(hasText("Bag size") and hasSetTextAction()).assertDoesNotExist()
            onNodeWithText("Save").performClick()

            assertEquals(340.0, form.size)
            assertEquals(listOf("save"), calls)
        }

    @Test
    fun `given a new bag when bought today is tapped twice then it is chosen and then not`() =
        runComposeUiTest {
            show()
            onNodeWithText("Bought today").performScrollTo().performClick().assertIsSelected()
            assertEquals(sampleToday, form.purchasedOn)
            onNodeWithText("Bought today").performClick()
            assertNull(form.purchasedOn)
        }

    @Test
    fun `given a finished bag when an opening date is picked then later days are not offered`() =
        runComposeUiTest {
            show(stored = finishedBag)
            onNodeWithText("Opened today").assertDoesNotExist()
            onNodeWithText("Pick opening date").performScrollTo().performClick()
            onNodeWithText("November 21", substring = true).assertIsNotEnabled()
            onNodeWithText("November 5", substring = true).performClick()
            onNodeWithText("OK").performClick()

            assertEquals(LocalDate(2026, 11, 5), form.openedOn)
            onNodeWithText("Opened 5 Nov 2026").performClick()
            assertNull(form.openedOn)
        }

    @Test
    fun `given a stored bag and a rejected token when shown then a login is offered`() =
        runComposeUiTest {
            show(stored = openBag, saveError = ErrorMessage.LoginExpired)

            onNodeWithText("Edit bag").assertIsDisplayed()
            onNodeWithText("Your bag is not changed.").assertIsDisplayed()
            onNodeWithText("Log in").performClick()

            assertEquals(listOf("login"), calls)
        }

    @Test
    fun `given a new bag when shown then it cannot be deleted`() = runComposeUiTest {
        show()

        onNodeWithText("Delete bag").assertDoesNotExist()
    }

    @Test
    fun `given a stored bag when deleting is cancelled and confirmed then only the last counts`() =
        runComposeUiTest {
            show(stored = finishedBag)
            onNodeWithText("Delete bag").performScrollTo().performClick()
            onNodeWithText("Its brews stay in the history of the bean.").assertIsDisplayed()
            onNodeWithText("Cancel").performClick()
            assertEquals(emptyList(), calls)

            onNodeWithText("Delete bag").performClick()
            onNodeWithText("Delete").performClick()

            assertEquals(listOf("delete"), calls)
        }

    @Test
    fun `given a stored bag that could not be changed when shown then that is said`() =
        runComposeUiTest {
            show(stored = finishedBag, saveError = ErrorMessage.BagNotFound)

            onNodeWithText("Your bag is not changed.").assertIsDisplayed()
        }
}
