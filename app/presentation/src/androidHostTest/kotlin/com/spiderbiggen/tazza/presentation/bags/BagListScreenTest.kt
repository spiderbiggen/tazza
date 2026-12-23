package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.usecases.Bags
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.finishedBag
import com.spiderbiggen.tazza.presentation.preview.openBag
import com.spiderbiggen.tazza.presentation.preview.sampleBags
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BagListScreenTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: BagListUiState) = setContent {
        val actions =
            BagListActions(
                onBagClick = { calls += it.value },
                onChooseBean = { calls += "choose" },
                onBuyAgain = { calls += "buy ${it.value}" },
                onLogin = { calls += "login" },
            )
        TazzaTheme { BagListScreen(state, actions, onRetry = { calls += "retry" }) }
    }

    private fun ComposeUiTest.showBags(bags: Bags = sampleBags) =
        show(BagListUiState.Content(bags, sampleToday))

    @Test
    fun `given open bags when shown then each has what is known of it`() = runComposeUiTest {
        showBags()

        onNodeWithText("Colombia").assertIsDisplayed()
        onNodeWithText("214 g left").assertIsDisplayed()
        onNodeWithText("In peak window").assertIsDisplayed()
        onNodeWithText("Resting \u00B7 ready in 4 d").assertIsDisplayed()
        onNodeWithText("Mystery Bag").assertIsDisplayed()

        onNodeWithText("Pink Bourbon").performClick()
        onNodeWithContentDescription("Add bag").performClick()
        assertEquals(listOf(openBag.id.value, "choose"), calls)
    }

    @Test
    fun `given a finished bean when opened then its bags can be opened or bought again`() =
        runComposeUiTest {
            showBags()
            onNodeWithText("Finished \u00B7 1").performClick()
            onNodeWithText("Kiln & Co \u00B7 1 bag \u00B7 13 brews").assertIsDisplayed()
            onNodeWithContentDescription("5 of 5").assertIsDisplayed()
            onNodeWithText("Buy again").assertDoesNotExist()

            onNodeWithText("Pink Bourbon").performClick()
            onNodeWithText("Finished 20 Nov 2026 \u00B7 13 brews").assertIsDisplayed()
            onNodeWithText("Roasted 20 Oct 2026").performClick()
            onNodeWithText("Buy again").performClick()

            assertEquals(listOf(finishedBag.id.value, "buy ${completeBean.id.value}"), calls)
        }

    @Test
    fun `given a search when it is typed then beans match by their name or roaster`() =
        runComposeUiTest {
            showBags()
            onNodeWithText("Finished \u00B7 1").performClick()

            listOf("bourbon", "KILN").forEach {
                onNodeWithText("Search finished bags").performTextReplacement(it)
                onNodeWithText("Pink Bourbon").assertIsDisplayed()
            }
            onNodeWithText("Search finished bags").performTextReplacement("gesha")
            onNodeWithText("Pink Bourbon").assertDoesNotExist()
            onNodeWithText("No finished bags match").assertIsDisplayed()
        }

    @Test
    fun `given finished bags without scores when shown then there are no stars`() =
        runComposeUiTest {
            val group = sampleBags.finished.single()
            val bag = group.bags.single().copy(scores = emptyList())
            showBags(Bags(emptyList(), listOf(group.copy(bags = listOf(bag)))))
            onNodeWithText("Finished \u00B7 1").performClick()

            onNode(hasContentDescription("of 5", substring = true)).assertDoesNotExist()
        }

    @Test
    fun `given no bags when shown then both lists say so`() = runComposeUiTest {
        showBags(Bags(emptyList(), emptyList()))
        onNodeWithText("Choose a bean").performClick()

        onNodeWithText("Finished \u00B7 0").performClick()

        onNodeWithText("You have no finished bags").assertIsDisplayed()
        assertEquals(listOf("choose"), calls)
    }

    @Test
    fun `given an error when shown then the action that helps is offered`() = runComposeUiTest {
        show(BagListUiState.Error(ErrorMessage.LoginExpired))
        onNode(hasText("Log in")).performClick()

        assertEquals(listOf("login"), calls)
    }
}
