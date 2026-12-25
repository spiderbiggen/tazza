package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.toCorrect
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BrewDetailScreenTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: BrewDetailUiState) = setContent {
        TazzaTheme {
            BrewDetailScreen(
                state,
                BrewDetailActions(
                    onBack = { calls += "back" },
                    onEdit = { calls += "edit" },
                    onRetry = { calls += "retry" },
                ),
            )
        }
    }

    private fun ComposeUiTest.show(brew: Brew) =
        show(BrewDetailUiState.Content(brew, sampleStart.toCorrect(brew)))

    private fun ComposeUiTest.assertFact(label: String, value: String) =
        onNode(hasText(label) and hasText(value)).assertExists()

    @Test
    fun `given a full brew when shown then all that was logged is there to read`() =
        runComposeUiTest {
            show(fullBrew.copy(tasteTags = listOf("Lemon", "Cocoa"), notes = "Too fast"))

            onNodeWithText("Pink Bourbon").assertIsDisplayed()
            assertFact("18 g", "dose")
            assertFact("36.5 g", "yield")
            assertFact("1:2.0", "ratio")
            assertFact("28 s", "time")
            assertFact("Method", "Espresso")
            assertFact("Grinder", "Sage the Smart Grinder Pro")
            assertFact("Grind", "4 / 7.5")
            assertFact("Taste", "Sour")
            assertFact("Taste tags", "Lemon, Cocoa")
            assertFact("Notes", "Too fast")

            onNodeWithContentDescription("Edit brew").performClick()
            assertEquals(listOf("edit"), calls)
        }

    @Test
    fun `given only the required values when shown then nothing else is mentioned`() =
        runComposeUiTest {
            show(minimalBrew)

            listOf("ratio", "time", "Brewer", "Bag", "Temperature", "Taste", "Notes").forEach {
                onNodeWithText(it).assertDoesNotExist()
            }
        }

    @Test
    fun `given a brew whose gear was deleted when shown then it says so`() = runComposeUiTest {
        show(
            minimalBrew.copy(
                methodId = MethodId("own"),
                grinderId = UserGrinderId("sold"),
                brewerId = UserBrewerId("broken"),
                bagId = BagId("gone"),
                waterG = 250.0,
                waterTempC = 94.0,
            )
        )

        assertFact("Method", "Deleted method")
        assertFact("Grinder", "Deleted grinder")
        assertFact("Brewer", "Deleted brewer")
        assertFact("Bag", "Deleted bag")
        assertFact("Temperature", "94 \u00B0C")
    }

    @Test
    fun `given a brew that is gone when shown then it only offers to go back`() = runComposeUiTest {
        show(BrewDetailUiState.Error(ErrorMessage.BrewNotFound))

        onNodeWithText("This brew no longer exists").assertIsDisplayed()
        onNodeWithContentDescription("Edit brew").assertDoesNotExist()
        onNodeWithText("Go back").performClick()

        assertEquals(listOf("back"), calls)
    }
}
