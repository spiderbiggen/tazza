package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FormProgress
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.components.LoadingIndicatorDelay
import com.spiderbiggen.tazza.presentation.navigation.BeanFormKey
import com.spiderbiggen.tazza.presentation.photos.PhotoForm
import com.spiderbiggen.tazza.presentation.preview.kilnRoaster
import com.spiderbiggen.tazza.presentation.preview.sampleBeanForm
import com.spiderbiggen.tazza.presentation.preview.sampleFlavorTags
import com.spiderbiggen.tazza.presentation.preview.sampleOrigins
import com.spiderbiggen.tazza.presentation.preview.sampleRoasters
import com.spiderbiggen.tazza.presentation.scan.LocalBarcodeScanner
import com.spiderbiggen.tazza.presentation.scan.ScanResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentSetOf
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BeanFormScreenTest {
    private var state by mutableStateOf(BeanFormUiState())
    private val texts = BeanFormTexts()
    private val calls = mutableListOf<String>()

    private val loaded =
        BeanFormUiState(
            BeanForm(name = "Gesha"),
            Choices.Loaded(sampleRoasters),
            Choices.Loaded(sampleFlavorTags),
        )

    /** The state as the mapper has it, with what follows from the form and the request. */
    private fun mapped(shown: BeanFormUiState): BeanFormUiState {
        val status =
            when {
                shown.isSending -> SendStatus.Sending
                else -> shown.sendError?.let(SendStatus::Failed) ?: SendStatus.Idle
            }
        return MapBeanFormUiState()(
            BeanFormKey(
                if (shown.isNew) null else BeanId("id"),
                if (shown.isUnknownBarcode) "870" else null,
            ),
            shown.form,
            BeanFormOptions(shown.roasters, shown.flavorTags, shown.origins),
            FormProgress(status, shown.photo),
            shown.loadError,
        )
    }

    private fun ComposeUiTest.show(shown: BeanFormUiState) {
        state = shown
        texts.show(shown.form)
        val actions =
            BeanFormActions(
                onEdit = { change ->
                    val form = change(state.form)
                    texts.show(form)
                    state = state.copy(form = form)
                },
                onSave = { calls += "save" },
                onDelete = { calls += "delete" },
                onRetry = { calls += "retry" },
                onRetryRoasters = { calls += "roasters" },
                onRetryFlavorTags = { calls += "tags" },
                onLogin = { calls += "login" },
                onBack = { calls += "back" },
            )
        setContent {
            // The view model copies what is typed into the form.
            LaunchedEffect(Unit) {
                snapshotFlow { texts.copyInto(BeanForm()) }
                    .collect { actions.onEdit { texts.copyInto(it) } }
            }
            CompositionLocalProvider(LocalBarcodeScanner provides { ScanResult.Scanned("871") }) {
                TazzaTheme { BeanFormScreen(mapped(state), texts, actions) }
            }
        }
    }

    @Test
    fun `given a region when its suggestion is chosen then the country is filled in`() =
        runComposeUiTest {
            show(loaded.copy(origins = sampleOrigins))

            onNodeWithText("Origin country").performScrollTo().performTextInput("yirga")
            onNodeWithText("Yirgacheffe, Ethiopia").performScrollTo().performClick()

            assertEquals("Ethiopia", state.form.origin)
            onNodeWithText("Yirgacheffe, Ethiopia").assertDoesNotExist()
        }

    @Test
    fun `given an empty form when a name is typed then it can be saved`() = runComposeUiTest {
        show(loaded.copy(form = BeanForm()))
        onNodeWithText("New bean").assertIsDisplayed()
        onNodeWithText("Save").assertIsNotEnabled()

        onNodeWithText("Name").performTextInput("Gesha")
        onNodeWithText("Save").assertIsEnabled().performClick()
        onNodeWithContentDescription("Go back").performClick()

        assertEquals(listOf("save", "back"), calls)
    }

    @Test
    fun `given part of a roaster's name when it is chosen then the form can be saved`() =
        runComposeUiTest {
            show(loaded)

            onNodeWithText("Roaster").performTextInput("kiln")
            onNodeWithText("Choose a roaster or clear this field.").assertExists()
            onNodeWithText("Save").assertIsNotEnabled()
            onNodeWithText("Nordlys Roasters").assertDoesNotExist()
            onNodeWithText("Add \u201Ckiln\u201D").assertExists()
            onNodeWithText("Kiln & Co").performScrollTo().performClick()

            val choice = RoasterChoice(kilnRoaster.name, kilnRoaster.id)
            assertEquals(choice, state.form.chosenRoaster)
            onNodeWithText("Choose a roaster or clear this field.").assertDoesNotExist()
            onNodeWithText("Added as a new roaster when you save.").assertDoesNotExist()
            onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun `given the whole name of a roaster when typed then adding it is not offered`() =
        runComposeUiTest {
            show(loaded)

            onNodeWithText("Roaster").performTextInput("kiln & co")

            onNodeWithText("Kiln & Co").assertExists()
            onNodeWithText("Add \u201C", substring = true).assertDoesNotExist()
        }

    @Test
    fun `given an unknown roaster when added then it says so until the text changes`() =
        runComposeUiTest {
            show(loaded)

            onNodeWithText("Roaster").performTextInput("Fornace")
            onNodeWithText("Add \u201CFornace\u201D").performScrollTo().performClick()

            assertEquals(RoasterChoice("Fornace", null), state.form.chosenRoaster)
            onNodeWithText("Added as a new roaster when you save.").assertExists()
            onNodeWithText("Save").assertIsEnabled()

            onNodeWithText("Roaster").performTextReplacement("Forn")
            onNodeWithText("Added as a new roaster when you save.").assertDoesNotExist()
            onNodeWithText("Save").assertIsNotEnabled()
        }

    @Test
    fun `given the optional choices when tapped then they are in the form`() = runComposeUiTest {
        show(loaded)

        listOf("Blend", "Medium-dark", "Floral").forEach {
            onNodeWithText(it).performScrollTo().performClick().assertIsSelected()
        }
        val form = state.form
        assertEquals(
            Triple(true, RoastLevel.MediumDark, persistentSetOf(FlavorTagId("floral"))),
            Triple(form.isBlend, form.roastLevel, form.flavorTags),
        )

        onNodeWithText("Medium-dark").performClick()
        assertEquals(null, state.form.roastLevel)
    }

    @Test
    fun `given the optional texts when typed then they are in the form`() = runComposeUiTest {
        show(loaded)

        val typed =
            listOf("Origin country", "Process", "Variety", "Tasting notes", "Barcode").onEach {
                onNodeWithText(it).performScrollTo().performTextInput("My $it")
            }
        waitForIdle()

        val form = state.form
        assertEquals(
            typed.map { "My $it" },
            listOf(form.origin, form.process, form.variety, form.flavorNotes, form.barcode),
        )
    }

    @Test
    fun `given choices that failed when retried then each has its own callback`() {
        val failed = Choices.Failed(ErrorMessage.Unavailable)
        listOf(loaded.copy(roasters = failed), loaded.copy(flavorTags = failed)).forEach {
            runComposeUiTest {
                show(it)
                onNodeWithText("Can't reach the server").performScrollTo().assertIsDisplayed()
                onNodeWithText("Save").assertIsEnabled()
                onNodeWithText("Retry").performClick()
            }
        }

        assertEquals(listOf("roasters", "tags"), calls)
    }

    @Test
    fun `given roasters that failed when one is typed then it cannot be added`() =
        runComposeUiTest {
            show(loaded.copy(roasters = Choices.Failed(ErrorMessage.Unavailable)))

            onNodeWithText("Roaster").performTextInput("Fornace")

            onNodeWithText("Add \u201C", substring = true).assertDoesNotExist()
            onNodeWithText("Save").assertIsNotEnabled()
        }

    @Test
    fun `given a save that runs when shown then there is progress and nothing can be changed`() =
        runComposeUiTest {
            show(loaded.copy(form = sampleBeanForm, isSending = true))

            onNodeWithContentDescription("Loading", useUnmergedTree = true).assertExists()
            onNodeWithText("Save").assertDoesNotExist()
            listOf("Name", "Roaster", "Blend", "Dark", "Fruity", "Tasting notes").forEach {
                onNodeWithText(it).assertIsNotEnabled()
            }
        }

    @Test
    fun `given each save error when shown then it says so and only offers a login if it helps`() {
        val expected =
            mapOf(
                ErrorMessage.Unavailable to "Can't reach the server",
                ErrorMessage.Unknown to "Something went wrong",
                ErrorMessage.LoginExpired to "Your login is no longer valid",
            )
        expected.forEach { (error, text) ->
            runComposeUiTest {
                show(loaded.copy(sendError = error))
                onNodeWithText(text).assertIsDisplayed()
                onNodeWithText("Your bean is not saved yet.").assertIsDisplayed()
                onNodeWithText("Save").assertIsEnabled()
                if (error == ErrorMessage.LoginExpired) onNodeWithText("Log in").performClick()
                else onNodeWithText("Log in").assertDoesNotExist()
            }
        }

        assertEquals(listOf("login"), calls)
    }

    private val existing = loaded.copy(form = sampleBeanForm.copy(isStarted = true), isNew = false)

    @Test
    fun `given an existing bean when deleted then it is confirmed first`() = runComposeUiTest {
        show(existing)
        onNodeWithText("Edit bean").assertIsDisplayed()

        onNodeWithText("Delete bean").performScrollTo().performClick()
        onNodeWithText("Delete \u201CPink Bourbon\u201D?").assertIsDisplayed()
        onNodeWithText("It disappears from the catalog for everyone.").assertIsDisplayed()
        assertEquals(emptyList(), calls)
        onNodeWithText("Delete").performClick()

        assertEquals(listOf("delete"), calls)
    }

    @Test
    fun `given a refusal when shown then it says why and that nothing changed`() =
        runComposeUiTest {
            show(existing.copy(sendError = ErrorMessage.UsedByOthers))

            onNodeWithText("You can no longer change this, because others use it")
                .assertIsDisplayed()
            onNodeWithText("The bean is not changed.").assertIsDisplayed()
        }

    @Test
    fun `given an existing bean that is not loaded when shown then there is no form`() =
        runComposeUiTest {
            show(BeanFormUiState(isNew = false))
            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds)
            onNodeWithContentDescription("Loading").assertIsDisplayed()
            onNodeWithText("Save").assertDoesNotExist()

            state = state.copy(loadError = ErrorMessage.Unavailable)
            onNodeWithText("Retry").performClick()

            assertEquals(listOf("retry"), calls)
        }

    @Test
    fun `given a photo when it is removed then the form offers to add one`() = runComposeUiTest {
        show(loaded.copy(form = BeanForm(name = "Gesha", photo = PhotoForm("old"))))

        onNodeWithContentDescription("Remove photo").performClick()

        onNodeWithText("Add a photo of the bag").assertExists()
        assertEquals(setOf("old"), state.form.photo.replaced)
    }

    @Test
    fun `given an unknown barcode when another is scanned then the field has that`() =
        runComposeUiTest {
            val scanned = loaded.copy(form = BeanForm(name = "Gesha", barcode = "870"))
            show(scanned.copy(isUnknownBarcode = true))
            onNodeWithText("This barcode is not in the catalog yet. Add the bean by hand.")
                .assertExists()

            onNodeWithText("Barcode").performScrollTo()
            onNodeWithContentDescription("Scan barcode").performClick()
            waitForIdle()

            assertEquals(BeanForm(name = "Gesha", barcode = "871"), state.form)
        }
}
