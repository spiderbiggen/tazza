package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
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
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.preview.sampleGearModels
import com.spiderbiggen.tazza.presentation.preview.storedGrinder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.collections.immutable.persistentListOf
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class GearFormScreenTest {
    private var state by mutableStateOf(GearFormUiState(GearKind.Grinder))
    private val texts = GearTexts()
    private val calls = mutableListOf<String>()
    private val loaded =
        GearFormUiState(GearKind.Grinder, models = Choices.Loaded(sampleGearModels))
    private val chosen = loaded.copy(form = GearForm("smart"))

    /** The state as the mapper has it, with what follows from the form and the request. */
    private fun mapped(shown: GearFormUiState): GearFormUiState {
        val status =
            when {
                shown.isSending -> SendStatus.Sending
                else -> shown.sendError?.let(SendStatus::Failed) ?: SendStatus.Idle
            }
        return MapGearFormUiState()(
            GearFormKey(shown.kind, "id", shown.isNew),
            shown.form,
            shown.models,
            shown.calibratedAt,
            status,
        )
    }

    private fun ComposeUiTest.show(shown: GearFormUiState) {
        state = shown
        texts.show(shown.form)
        val actions =
            GearFormActions(
                onEdit = { change -> state = state.copy(form = change(state.form)) },
                onSave = { calls += "save" },
                onRetry = { calls += "models" },
                onDelete = { calls += "delete" },
                onLogin = { calls += "login" },
                onBack = { calls += "back" },
            )
        setContent {
            // The view model copies what is typed into the form.
            LaunchedEffect(Unit) {
                snapshotFlow { texts.copyInto(GearForm()) }
                    .collect { actions.onEdit { texts.copyInto(it) } }
            }
            TazzaTheme { GearFormScreen(mapped(state), texts, actions) }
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

        assertEquals(GearForm("smart", "Kitchen", "Burr at 6"), state.form)
    }

    @Test
    fun `given models that failed when retried then the callback runs`() = runComposeUiTest {
        show(GearFormUiState(GearKind.Grinder, models = Choices.Failed(ErrorMessage.Unavailable)))
        onNodeWithText("Can't reach the server").assertIsDisplayed()
        onNodeWithText("Save").assertIsNotEnabled()

        onNodeWithText("Retry").performClick()

        assertEquals(listOf("models"), calls)
    }

    @Test
    fun `given a save that runs when shown then there is progress and nothing can be changed`() =
        runComposeUiTest {
            show(chosen.copy(isSending = true))

            onNodeWithContentDescription("Loading", useUnmergedTree = true).assertExists()
            listOf("Two Dials", "Nickname", "Notes").forEach {
                onNodeWithText(it).assertIsNotEnabled()
            }
        }

    @Test
    fun `given a rejected token when log in is tapped then the callback runs`() = runComposeUiTest {
        show(chosen.copy(sendError = ErrorMessage.LoginExpired))
        onNodeWithText("Your login is no longer valid").assertIsDisplayed()
        onNodeWithText("Your grinder is not saved yet.").assertIsDisplayed()

        onNodeWithText("Log in").performClick()

        assertEquals(listOf("login"), calls)
    }

    private val existing =
        GearFormUiState(
            GearKind.Grinder,
            isNew = false,
            form = GearForm().startedFrom(storedGrinder),
            models = Choices.Loaded(persistentListOf(sampleGearModels.first())),
            calibratedAt = storedGrinder.calibratedAt,
        )

    @Test
    fun `given an own grinder when shown then its model is fixed and the burrs can be moved`() =
        runComposeUiTest {
            show(existing)
            onNodeWithText("Edit grinder").assertIsDisplayed()
            onNodeWithText("Kitchen").assertIsDisplayed()
            onNodeWithText("Sage the Smart Grinder Pro").assertHasNoClickAction()
            onNodeWithText("Settings count since 2 Dec 2026", substring = true).assertExists()

            onNodeWithText("I moved the burrs").performScrollTo().performClick()

            assertTrue(state.form.hasMovedBurrs)
        }

    @Test
    fun `given an own grinder when deleted then it asks first`() = runComposeUiTest {
        show(existing)
        onNodeWithText("Delete grinder").performScrollTo().performClick()
        onNodeWithText("Brews you made with it stay in the history.").assertIsDisplayed()
        onNodeWithText("Cancel").performClick()
        assertEquals(emptyList(), calls)

        onNodeWithText("Delete grinder").performClick()
        onNodeWithText("Delete").performClick()

        assertEquals(listOf("delete"), calls)
        onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test
    fun `given an own brewer when shown then there are no burrs`() = runComposeUiTest {
        show(existing.copy(kind = GearKind.Brewer, sendError = ErrorMessage.Unavailable))

        onNodeWithText("Edit brewer").assertIsDisplayed()
        onNodeWithText("Delete brewer").assertExists()
        onNodeWithText("Your brewer is not changed.").assertIsDisplayed()
        onNodeWithText("Burrs").assertDoesNotExist()
    }

    @Test
    fun `given a grinder that is gone when shown then only going back is offered`() =
        runComposeUiTest {
            show(existing.copy(models = Choices.Failed(ErrorMessage.GearNotFound)))
            onNodeWithText("This is no longer in your gear").assertIsDisplayed()
            onNodeWithText("Save").assertDoesNotExist()

            onNodeWithText("Go back").performClick()

            assertEquals(listOf("back"), calls)
        }
}
