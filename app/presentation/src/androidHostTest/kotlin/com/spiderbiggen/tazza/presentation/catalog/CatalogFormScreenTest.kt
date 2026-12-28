package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.LoadingIndicatorDelay
import com.spiderbiggen.tazza.presentation.navigation.CatalogFormKey
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class CatalogFormScreenTest {
    private val called = mutableListOf<String>()
    private var state by mutableStateOf(CatalogFormUiState(CatalogKind.Roaster))

    /** The state as the mapper has it, with what follows from the form and the request. */
    private fun mapped(shown: CatalogFormUiState): CatalogFormUiState {
        val status =
            when {
                shown.isSending -> SendStatus.Sending
                else -> shown.sendError?.let(SendStatus::Failed) ?: SendStatus.Idle
            }
        return MapCatalogFormUiState()(
            CatalogFormKey(shown.kind, "id", shown.isNew),
            shown.form,
            FormProgress(status, shown.photo),
            shown.loadError,
        )
    }

    private fun ComposeUiTest.show(shown: CatalogFormUiState) {
        state = shown
        val actions =
            CatalogFormActions(
                onEdit = { state = state.copy(form = it(state.form)) },
                onSave = { called += "save" },
                onDelete = { called += "delete" },
                onRetry = { called += "retry" },
                onLogin = { called += "login" },
                onBack = { called += "back" },
            )
        setContent {
            TazzaTheme { CatalogFormScreen(mapped(state), CatalogTexts(shown.form), actions) }
        }
    }

    @Test
    fun `given a new roaster when shown then it can be saved once it is complete`() =
        runComposeUiTest {
            show(CatalogFormUiState(CatalogKind.Roaster))
            listOf("New roaster", "Name", "Country", "Website").forEach {
                onNodeWithText(it).assertIsDisplayed()
            }
            onNodeWithText("Delete roaster").assertDoesNotExist()
            onNodeWithText("Save").assertIsNotEnabled()

            state = state.copy(form = CatalogForm(mapOf(CatalogField.Name to "Nordlys")))
            onNodeWithText("Save").assertIsEnabled().performClick()

            assertEquals(listOf("save"), called)
        }

    @Test
    fun `given a grinder when two dials are chosen then there are fields for both`() =
        runComposeUiTest {
            show(CatalogFormUiState(CatalogKind.Grinder))
            onNodeWithText("Clicks").assertIsSelected()
            onNodeWithText("Lower").assertIsSelected()
            onAllNodesWithText("Highest").assertCountEquals(1)

            onNodeWithText("Coarse and fine dial").performScrollTo().performClick()
            onNodeWithText("Higher").performScrollTo().performClick()

            onAllNodesWithText("Highest").assertCountEquals(2)
            assertEquals(GrinderScale.CoarseFine, state.form.scale)
            assertEquals(FinerIs.Higher, state.form.finerIs)
        }

    @Test
    fun `given a brewer when its choices are tapped then they are in the form`() =
        runComposeUiTest {
            show(CatalogFormUiState(CatalogKind.Brewer))
            onNodeWithText("Immersion").performScrollTo().performClick()
            onNodeWithText("You choose it").performScrollTo().performClick()
            onNodeWithText("Notes").assertExists()

            assertEquals(MethodCategory.Immersion, state.form.category)
            assertEquals(TempControl.Adjustable, state.form.tempControl)
        }

    @Test
    fun `given an existing row when deleted then it is confirmed first`() = runComposeUiTest {
        val form = CatalogForm(mapOf(CatalogField.Name to "Nordlys"), isStarted = true)
        show(CatalogFormUiState(CatalogKind.Roaster, isNew = false, form = form))
        onNodeWithText("Edit roaster").assertIsDisplayed()

        onNodeWithText("Delete roaster").performScrollTo().performClick()
        onNodeWithText("Delete \u201CNordlys\u201D?").assertIsDisplayed()
        onNodeWithText("It disappears from the catalog for everyone.").assertIsDisplayed()
        onNodeWithText("Cancel").performClick()
        assertEquals(emptyList(), called)

        onNodeWithText("Delete roaster").performClick()
        onNode(hasText("Delete") and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf("delete"), called)
    }

    @Test
    fun `given each refusal when shown then it is explained`() = runComposeUiTest {
        val refused =
            CatalogFormUiState(
                CatalogKind.Grinder,
                isNew = false,
                form = CatalogForm(isStarted = true),
                sendError = ErrorMessage.UsedByOthers,
            )
        show(refused)
        onNodeWithText("You can no longer change this, because others use it").assertIsDisplayed()
        onNodeWithText("Nothing was changed.").assertIsDisplayed()

        state = refused.copy(sendError = ErrorMessage.InUse)
        onNodeWithText("This is still used, so it cannot be deleted").assertIsDisplayed()

        state = refused.copy(isNew = true, sendError = ErrorMessage.LoginExpired)
        onNodeWithText("It was not added to the catalog.").assertIsDisplayed()
        onNodeWithText("Log in").performClick()
        assertEquals(listOf("login"), called)
    }

    @Test
    fun `given an existing row that is not loaded when shown then there is no form`() =
        runComposeUiTest {
            show(CatalogFormUiState(CatalogKind.Brewer, isNew = false))
            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds)
            onNodeWithContentDescription("Loading").assertIsDisplayed()
            onNodeWithText("Save").assertDoesNotExist()

            state = state.copy(loadError = ErrorMessage.Unavailable)
            onNodeWithText("Retry").performClick()
            state = state.copy(loadError = ErrorMessage.NotInCatalog)
            onNodeWithText("This is no longer in the catalog").assertIsDisplayed()
            onNodeWithText("Go back").performClick()

            assertEquals(listOf("retry", "back"), called)
        }
}
