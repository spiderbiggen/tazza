package com.spiderbiggen.tazza.presentation.bags

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.usecases.recipesFor
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.finishedDetail
import com.spiderbiggen.tazza.presentation.preview.openDetail
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BagDetailScreenTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: BagDetailUiState) = setContent {
        val actions =
            BagDetailActions(
                onBack = { calls += "back" },
                onRetry = { calls += "retry" },
                onLogin = { calls += "login" },
                onBrew = { calls += "brew ${it.id.value}" },
                onStartRecipe = { calls += "start ${it.recipe?.name}" },
                onEdit = { calls += "edit ${it.id.value}" },
                onToggleFinished = { calls += "finish" },
                onDelete = { calls += "delete" },
            )
        TazzaTheme { BagDetailScreen(state, actions) }
    }

    @Test
    fun `given an open bag when shown then its facts and actions are there`() = runComposeUiTest {
        show(BagDetailUiState.Content(openDetail, sampleToday))

        onNodeWithText("In peak window").assertIsDisplayed()
        onNodeWithText("Roasted 10 Dec 2026 \u00B7 14 days").assertIsDisplayed()
        onNodeWithText("232 g left of 250 g").assertIsDisplayed()
        onNodeWithText("about 12 brews").assertIsDisplayed()

        listOf("Edit", "Finish", "Brew this bag").forEach { onNodeWithText(it).performClick() }
        assertEquals(listOf("edit open", "finish", "brew open"), calls)
    }

    @Test
    fun `given recipes when shown then each tells its amounts and can be started`() =
        runComposeUiTest {
            val recipes = sampleHome.recipesFor(openDetail.bag.id)
            show(BagDetailUiState.Content(openDetail.copy(recipes = recipes), sampleToday))

            onNodeWithText("Recipes for this bean").assertIsDisplayed()
            onNodeWithText("18 g to 36 g \u00B7 Grind 13").performClick()

            assertEquals(listOf("start Classic espresso"), calls)
        }

    @Test
    fun `given a finished bag when shown then it can be reopened but not brewed`() =
        runComposeUiTest {
            show(BagDetailUiState.Content(finishedDetail, sampleToday))

            onNodeWithText("Finished 20 Nov 2026").assertIsDisplayed()
            onNodeWithText("Paid 14.50").assertIsDisplayed()
            onNodeWithText("Gift").assertIsDisplayed()
            onNodeWithText("Past peak").assertDoesNotExist()
            onNodeWithText("Brew this bag").assertDoesNotExist()
            onNodeWithText("Reopen").performClick()

            assertEquals(listOf("finish"), calls)
        }

    @Test
    fun `given a bag without a weight when shown then nothing is said about what is left`() =
        runComposeUiTest {
            val bag = openDetail.bag.copy(weightG = null, roastedOn = null)
            show(BagDetailUiState.Content(openDetail.copy(bag = bag), sampleToday))

            onNodeWithText("No roast date").assertIsDisplayed()
            onNodeWithText("Paid", substring = true).assertDoesNotExist()
            onNodeWithText("left", substring = true).assertDoesNotExist()
            onNodeWithText("about", substring = true).assertDoesNotExist()
        }

    @Test
    fun `given a question to delete when cancelled then the bag stays`() = runComposeUiTest {
        show(BagDetailUiState.Content(openDetail, sampleToday))

        onNodeWithText("Delete").performClick()
        onNodeWithText("Its brews stay in the history of the bean.").assertIsDisplayed()
        onNodeWithText("Cancel").performClick()

        onNodeWithText("Delete this bag?").assertDoesNotExist()
        assertEquals(emptyList(), calls)
    }

    @Test
    fun `given a change that failed when shown then it says why and offers what helps`() =
        runComposeUiTest {
            show(
                BagDetailUiState.Content(
                    openDetail,
                    sampleToday,
                    changeError = ErrorMessage.LoginExpired,
                )
            )

            onNodeWithText("Your bag is not changed.").assertIsDisplayed()
            onNodeWithText("Log in").performClick()

            assertEquals(listOf("login"), calls)
        }

    @Test
    fun `given a running change when shown then nothing else can be started`() = runComposeUiTest {
        show(BagDetailUiState.Content(openDetail, sampleToday, isChanging = true))

        listOf("Edit", "Finish", "Delete", "Brew this bag").forEach {
            onNodeWithText(it).assertIsNotEnabled()
        }
    }

    @Test
    fun `given a bag that is gone when shown then going back is offered`() = runComposeUiTest {
        show(BagDetailUiState.Error(ErrorMessage.BagNotFound))

        onNodeWithText("This bag no longer exists").assertIsDisplayed()
        onNodeWithText("Go back").performClick()

        assertEquals(listOf("back"), calls)
    }
}
