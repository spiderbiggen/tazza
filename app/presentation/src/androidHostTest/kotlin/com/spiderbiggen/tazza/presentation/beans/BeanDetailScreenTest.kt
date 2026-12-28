package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.components.LoadingIndicatorDelay
import com.spiderbiggen.tazza.presentation.preview.blendBean
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BeanDetailScreenTest {
    private var backs = 0
    private var retries = 0

    private var logs = 0
    private var brewRetries = 0
    private var logins = 0

    private fun ComposeUiTest.show(
        state: BeanDetailUiState,
        brews: BrewsUiState = BrewsUiState.LoggedOut,
    ) = setContent {
        val actions =
            BeanDetailActions(
                onBack = { backs++ },
                onRetry = { retries++ },
                onLogBrew = { logs++ },
                onRetryBrews = { brewRetries++ },
                onLogin = { logins++ },
            )
        TazzaTheme { BeanDetailScreen(state, brews, actions) }
    }

    private fun ComposeUiTest.showBrews(brews: BrewsUiState) =
        show(BeanDetailUiState.Content(completeDetail), brews)

    @Test
    fun `given a complete bean when shown then every fact is there`() = runComposeUiTest {
        show(BeanDetailUiState.Content(completeDetail))

        onNodeWithContentDescription("Kiln & Co").assertIsDisplayed()
        onNodeWithText("Pink Bourbon").assertIsDisplayed()
        onNodeWithText("Colombia").assertIsDisplayed()
        onNodeWithContentDescription("Medium-light roast").assertIsDisplayed()
        onNodeWithText("Red apple").assertIsDisplayed().assertHasNoClickAction()
        onNodeWithText("Caramel").assertIsDisplayed()
        onNodeWithText("Process").assertTextEquals("Process", "Washed")
        onNodeWithText("Variety").assertTextEquals("Variety", "Bourbon")
        onNodeWithText("Flavour").assertTextEquals("Flavour", "Fruity, Sweet")
    }

    @Test
    fun `given a bean with only a name when shown then no other text or meter is there`() =
        runComposeUiTest {
            show(BeanDetailUiState.Content(BeanDetail(nameOnlyBean, null, emptyList())))

            onNodeWithText("Mystery Bag").assertIsDisplayed()
            // The name and the two buttons.
            onAllNodesWithText("", substring = true).assertCountEquals(3)
            onNode(hasContentDescription("roast", substring = true)).assertDoesNotExist()
        }

    @Test
    fun `given a blend with a country when shown then its origin is blend`() = runComposeUiTest {
        show(BeanDetailUiState.Content(BeanDetail(blendBean, null, emptyList())))

        onNodeWithText("Blend").assertIsDisplayed()
        onNode(hasText("Brazil")).assertDoesNotExist()
    }

    @Test
    fun `given a bean that is gone when shown then the only action goes back`() = runComposeUiTest {
        show(BeanDetailUiState.Error(ErrorMessage.BeanNotFound))

        onNodeWithText("This bean no longer exists").assertIsDisplayed()
        onNodeWithText("Retry").assertDoesNotExist()
        onNodeWithText("Go back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `given an unreachable server when retry is tapped then the callback runs`() =
        runComposeUiTest {
            show(BeanDetailUiState.Error(ErrorMessage.Unavailable))

            onNodeWithText("Can't reach the server").assertIsDisplayed()
            onNodeWithText("Retry").performClick()

            assertEquals(1, retries)
        }

    @Test
    fun `given any state when the back button is tapped then the callback runs`() =
        runComposeUiTest {
            show(BeanDetailUiState.Loading)

            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds)
            onNodeWithContentDescription("Loading").assertIsDisplayed()
            onNodeWithContentDescription("Go back").performClick()

            assertEquals(1, backs)
        }

    @Test
    fun `given a logged-out user when shown then logging is offered without a brew section`() =
        runComposeUiTest {
            showBrews(BrewsUiState.LoggedOut)

            onNodeWithText("Brews").assertDoesNotExist()
            onNodeWithText("Log brew").performClick()

            assertEquals(1, logs)
        }

    @Test
    fun `given a full and a minimal brew when shown then each has the values that were logged`() =
        runComposeUiTest {
            showBrews(BrewsUiState.Content(persistentListOf(fullBrew, minimalBrew)))

            onNode(hasScrollToIndexAction()).performScrollToIndex(2)
            onNodeWithText("Grind 4 / 7.5 \u00B7 18 g in \u00B7 36.5 g out \u00B7 28 s \u00B7 Sour")
                .assertIsDisplayed()
            onNodeWithText("22 Dec 2026", substring = true).assertIsDisplayed()
            onNodeWithContentDescription("3 of 5", useUnmergedTree = true).assertIsDisplayed()

            onNode(hasScrollToIndexAction()).performScrollToIndex(3)
            onNodeWithText("Grind 15 \u00B7 18 g in").assertIsDisplayed()
        }

    @Test
    fun `given each nudge when shown then the setting and its reason are above the brews`() {
        fun nudge(last: Double, rating: BrewRating, suggested: Double) =
            GrindNudge(GrindSetting(last), rating, GrindSetting(suggested))
        val expected =
            mapOf(
                nudge(14.0, BrewRating.Sour, 13.0) to
                    listOf(
                        "Next grind: 13",
                        "One step finer, because the last one at 14 was sour.",
                    ),
                nudge(14.0, BrewRating.Bitter, 15.0) to
                    listOf(
                        "Next grind: 15",
                        "One step coarser, because the last one at 14 was bitter.",
                    ),
                nudge(14.0, BrewRating.Balanced, 14.0) to
                    listOf(
                        "Next grind: 14",
                        "Stay there, because the last one at 14 was balanced.",
                    ),
                nudge(1.0, BrewRating.Sour, 1.0) to
                    listOf(
                        "Next grind: 1",
                        "The last one at 1 was sour, but your grinder cannot go finer.",
                    ),
                nudge(60.0, BrewRating.Bitter, 60.0) to
                    listOf(
                        "Next grind: 60",
                        "The last one at 60 was bitter, but your grinder cannot go coarser.",
                    ),
                GrindNudge(
                    GrindSetting(4.0, 7.0),
                    BrewRating.Bitter,
                    GrindSetting(4.0, 7.5),
                ) to
                    listOf(
                        "Next grind: 4 / 7.5",
                        "One step coarser, because the last one at 4 / 7 was bitter.",
                    ),
            )
        expected.forEach { (nudge, texts) ->
            runComposeUiTest {
                showBrews(BrewsUiState.Content(persistentListOf(minimalBrew), nudge))

                onNode(hasScrollToIndexAction()).performScrollToNode(hasText(texts.first()))
                onNodeWithText(texts.first())
                    .assertIsDisplayed()
                    .assertTextEquals(*texts.toTypedArray())
            }
        }
    }

    @Test
    fun `given brews without a nudge when shown then no setting is suggested`() = runComposeUiTest {
        showBrews(BrewsUiState.Content(persistentListOf(minimalBrew)))

        onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        onNodeWithText("Next grind", substring = true).assertDoesNotExist()
    }

    @Test
    fun `given no brews when shown then it says so`() = runComposeUiTest {
        showBrews(BrewsUiState.Content(persistentListOf()))

        onNodeWithText("No brews yet").assertExists()
    }

    @Test
    fun `given brews that load when shown then the bean is there with a progress indicator`() =
        runComposeUiTest {
            showBrews(BrewsUiState.Loading)

            onNodeWithText("Pink Bourbon").assertIsDisplayed()
            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds)
            onNodeWithContentDescription("Loading").assertExists()
        }

    @Test
    fun `given brews that failed when retry is tapped then the bean stays and the callback runs`() =
        runComposeUiTest {
            showBrews(BrewsUiState.Error(ErrorMessage.Unavailable))

            onNodeWithText("Pink Bourbon").assertIsDisplayed()
            onNodeWithText("Can't reach the server").assertExists()
            onNodeWithText("Retry").performScrollTo().performClick()

            assertEquals(1, brewRetries)
            assertEquals(0, retries)
        }

    @Test
    fun `given a rejected token when log in is tapped then the callback runs`() = runComposeUiTest {
        showBrews(BrewsUiState.Error(ErrorMessage.LoginExpired))

        onNodeWithText("Your login is no longer valid").assertExists()
        onNodeWithText("Log in").performScrollTo().performClick()

        assertEquals(1, logins)
    }

    @Test
    fun `given who may change the bean when shown then only they are offered to edit it`() {
        var edits = 0
        listOf({ edits++ }, null).forEach { onEdit ->
            runComposeUiTest {
                val actions = BeanDetailActions(onEdit = onEdit?.let { { it() } })
                val state = BeanDetailUiState.Content(completeDetail)
                setContent {
                    TazzaTheme { BeanDetailScreen(state, BrewsUiState.LoggedOut, actions) }
                }
                if (onEdit == null) onNodeWithContentDescription("Edit bean").assertDoesNotExist()
                else onNodeWithContentDescription("Edit bean").performClick()
            }
        }

        assertEquals(1, edits)
    }
}
