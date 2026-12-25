package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.usecases.Gear
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.sampleGear
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class GearScreenTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: GearUiState) = setContent {
        val actions =
            GearActions(
                onAdd = { calls += "add $it" },
                onOpen = { kind, id -> calls += "$kind $id" },
                onSettings = { calls += "settings ${it.value}" },
                onLogin = { calls += "login" },
            )
        TazzaTheme { GearScreen(state, actions, onRetry = { calls += "retry" }) }
    }

    @Test
    fun `given gear when shown then each has its name and what is known of its model`() =
        runComposeUiTest {
            show(GearUiState.Content(sampleGear))
            onNodeWithText("Sage the Smart Grinder Pro").assertIsDisplayed()
            onNodeWithText("Settings 1 to 60").assertIsDisplayed()
            onNodeWithText("Coarse 1 to 60 \u00B7 Fine 0 to 9").assertIsDisplayed()
            onNodeWithText("Espresso \u00B7 temperature not known").assertIsDisplayed()

            onNodeWithText("Kitchen").performClick()
            onNodeWithText("Sage the Bambino Plus").performClick()
            onNodeWithContentDescription("Grind settings, Kitchen").performClick()

            assertEquals(listOf("Grinder kitchen", "Brewer mine", "settings kitchen"), calls)
        }

    @Test
    fun `given no gear when shown then each kind can be added`() = runComposeUiTest {
        show(GearUiState.Content(Gear(emptyList(), emptyList())))
        onNodeWithText("You have no grinders yet").assertIsDisplayed()
        onNodeWithText("You have no brewers yet").assertIsDisplayed()

        onNodeWithContentDescription("Add grinder").performClick()
        onNodeWithContentDescription("Add brewer").performClick()

        assertEquals(listOf("add Grinder", "add Brewer"), calls)
    }

    @Test
    fun `given a logged-out user when log in is tapped then the callback runs`() =
        runComposeUiTest {
            show(GearUiState.LoggedOut)
            onNodeWithText("Log in to see your gear").assertIsDisplayed()

            onNodeWithText("Log in").performClick()

            assertEquals(listOf("login"), calls)
        }

    @Test
    fun `given a failure when retry is tapped then the callback runs`() = runComposeUiTest {
        show(GearUiState.Error(ErrorMessage.Unavailable))

        onNodeWithText("Retry").performClick()

        assertEquals(listOf("retry"), calls)
    }
}
