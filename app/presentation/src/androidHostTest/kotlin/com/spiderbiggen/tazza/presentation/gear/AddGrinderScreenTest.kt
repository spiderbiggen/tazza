package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.preview.sampleModels
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AddGrinderScreenTest {
    private var state by mutableStateOf(AddGrinderUiState())
    private val texts = AddGrinderTexts()
    private val calls = mutableListOf<String>()
    private val loaded = AddGrinderUiState(models = Choices.Loaded(sampleModels))
    private val chosen = loaded.copy(form = AddGrinderForm("smart"))

    private fun ComposeUiTest.show(shown: AddGrinderUiState) {
        state = shown
        texts.show(shown.form)
        val actions =
            AddGrinderActions(
                onEdit = { change -> state = state.copy(form = change(state.form)) },
                onSave = { calls += "save" },
                onRetryModels = { calls += "models" },
                onLogin = { calls += "login" },
                onBack = { calls += "back" },
            )
        setContent {
            // The view model copies what is typed into the form.
            LaunchedEffect(Unit) {
                snapshotFlow { texts.copyInto(AddGrinderForm()) }
                    .collect { actions.onEdit { texts.copyInto(it) } }
            }
            TazzaTheme { AddGrinderScreen(state, texts, actions) }
        }
    }

    @Test
    fun `given models when one is chosen by its other name then the form can be saved`() =
        runComposeUiTest {
            show(loaded)
            onNodeWithText("New grinder").assertIsDisplayed()
            onNodeWithText("Two Dials").assertIsDisplayed()
            onNodeWithText("Save").assertIsNotEnabled()

            onNodeWithText("Breville the Smart Grinder Pro").performClick()

            onNodeWithText("Sage the Smart Grinder Pro").assertIsSelected()
            onNodeWithText("Save").assertIsEnabled().performClick()
            onNodeWithContentDescription("Go back").performClick()
            assertEquals(listOf("save", "back"), calls)
        }

    @Test
    fun `given the optional texts when typed then they are in the form`() = runComposeUiTest {
        show(chosen)

        onNodeWithText("Nickname").performScrollTo().performTextInput("Kitchen")
        onNodeWithText("Notes").performScrollTo().performTextInput("Burr at 6")
        waitForIdle()

        assertEquals(AddGrinderForm("smart", "Kitchen", "Burr at 6"), state.form)
    }

    @Test
    fun `given models that failed when retried then the callback runs`() = runComposeUiTest {
        show(AddGrinderUiState(models = Choices.Failed(ErrorMessage.Unavailable)))
        onNodeWithText("Can't reach the server").assertIsDisplayed()
        onNodeWithText("Save").assertIsNotEnabled()

        onNodeWithText("Retry").performClick()

        assertEquals(listOf("models"), calls)
    }

    @Test
    fun `given a save that runs when shown then there is progress and nothing can be changed`() =
        runComposeUiTest {
            show(chosen.copy(isSaving = true))

            onNodeWithContentDescription("Loading", useUnmergedTree = true).assertExists()
            listOf("Two Dials", "Nickname", "Notes").forEach {
                onNodeWithText(it).assertIsNotEnabled()
            }
        }

    @Test
    fun `given a rejected token when log in is tapped then the callback runs`() = runComposeUiTest {
        show(chosen.copy(saveError = ErrorMessage.LoginExpired))
        onNodeWithText("Your login is no longer valid").assertIsDisplayed()
        onNodeWithText("Your grinder is not saved yet.").assertIsDisplayed()

        onNodeWithText("Log in").performClick()

        assertEquals(listOf("login"), calls)
    }
}
