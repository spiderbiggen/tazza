package com.spiderbiggen.tazza.presentation.brews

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
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import arrow.core.right
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.toCorrect
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.preview.kettle
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.nudgedStart
import com.spiderbiggen.tazza.presentation.preview.openBag
import com.spiderbiggen.tazza.presentation.preview.ownBambino
import com.spiderbiggen.tazza.presentation.preview.sampleForm
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.preview.twoDialForm
import com.spiderbiggen.tazza.presentation.preview.twoGrindersStart
import com.spiderbiggen.tazza.presentation.preview.with
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class LogBrewScreenTest {
    private var state by mutableStateOf<LogBrewUiState>(LogBrewUiState.Loading)
    private val texts = LogBrewTexts()
    private var saves = 0
    private var retries = 0
    private var logins = 0
    private var backs = 0
    private var grinderAdds = 0

    private val form
        get() = (state as LogBrewUiState.Content).form

    /** The state as the mapper has it, with what follows from the form and the request. */
    private fun mapped(shown: LogBrewUiState): LogBrewUiState {
        if (shown !is LogBrewUiState.Content) return shown
        val status =
            when {
                shown.isSaving -> SendStatus.Sending
                else -> shown.saveError?.let(SendStatus::Failed) ?: SendStatus.Idle
            }
        val loaded = LoadedStart(shown.start, shown.grinderError)
        return MapLogBrewUiState()(shown.isCorrection, loaded.right(), shown.form, status)
    }

    private fun ComposeUiTest.show(shown: LogBrewUiState) {
        state = shown
        (shown as? LogBrewUiState.Content)?.let { texts.show(it.form) }
        val actions =
            LogBrewActions(
                onEdit = { change ->
                    val content = state as? LogBrewUiState.Content ?: return@LogBrewActions
                    val form = change(content.form)
                    texts.show(form)
                    state = content.copy(form = form)
                },
                onSave = { saves++ },
                onRetry = { retries++ },
                onLogin = { logins++ },
                onBack = { backs++ },
                onAddGrinder = { grinderAdds++ },
            )
        setContent {
            // The view model copies what is typed into the form.
            LaunchedEffect(Unit) {
                snapshotFlow { texts.copyInto(LogBrewForm()) }
                    .collect { actions.onEdit { texts.copyInto(it) } }
            }
            TazzaTheme { LogBrewScreen(mapped(state), texts, actions) }
        }
    }

    private fun ComposeUiTest.showForm(
        form: LogBrewForm = sampleForm,
        start: BrewStart = sampleStart,
    ) = show(LogBrewUiState.Content(start, form))

    @Test
    fun `given one dial when stepped and typed then its value changes inside the range`() =
        runComposeUiTest {
            showForm()
            onNodeWithText("Pink Bourbon").assertIsDisplayed()
            onNodeWithText("Sage the Smart Grinder Pro").assertIsDisplayed()
            onNodeWithText("Coarse").assertDoesNotExist()

            onNodeWithContentDescription("Increase grind").performClick()
            onNodeWithContentDescription("Grind").assertTextEquals("15")
            onNodeWithContentDescription("Decrease grind").performClick().performClick()
            onNodeWithContentDescription("Grind").assertTextEquals("13")

            onNodeWithContentDescription("Grind").performTextReplacement("60")
            onNodeWithContentDescription("Increase grind").assertIsNotEnabled()
            onNodeWithContentDescription("Grind").performTextReplacement("61")
            onNodeWithText("Save").assertIsNotEnabled()
            onNodeWithContentDescription("Grind").performTextReplacement("1")
            onNodeWithContentDescription("Decrease grind").assertIsNotEnabled()
            onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun `given open bags when one is tapped and tapped again then it is chosen and then none`() =
        runComposeUiTest {
            val second = openBag.copy(id = BagId("second"), roastedOn = null, weightG = null)
            showForm(start = sampleStart.copy(bags = listOf(openBag, second)))

            onNodeWithText("Roasted 10 Dec 2026 \u00B7 250 g").performClick().assertIsSelected()
            onNodeWithText("No roast date").performClick().assertIsSelected()
            assertEquals(second.id, (state as LogBrewUiState.Content).form.bagId)

            onNodeWithText("No roast date").performClick()
            assertNull((state as LogBrewUiState.Content).form.bagId)
        }

    @Test
    fun `given no open bags when shown then the form does not mention bags`() = runComposeUiTest {
        showForm()

        onNodeWithText("Bag").assertDoesNotExist()
    }

    @Test
    fun `given an empty grind when shown then it has to be typed`() = runComposeUiTest {
        showForm(sampleForm.copy(main = ""))

        onNodeWithContentDescription("Increase grind").assertIsNotEnabled()
        onNodeWithContentDescription("Decrease grind").assertIsNotEnabled()
        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithContentDescription("Grind").performTextInput("12")

        onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun `given two dials when stepped then each moves by its own step`() = runComposeUiTest {
        showForm(twoDialForm, twoGrindersStart)

        onNodeWithContentDescription("Increase coarse").performClick()
        onNodeWithContentDescription("Decrease fine").performClick()

        onNodeWithContentDescription("Coarse").assertTextEquals("5")
        onNodeWithContentDescription("Fine").assertTextEquals("6.5")
    }

    @Test
    fun `given several grinders when another is chosen then its last setting is shown`() =
        runComposeUiTest {
            showForm(start = twoGrindersStart)
            onNodeWithText("Sage the Smart Grinder Pro").assertIsSelected()

            onNodeWithText("Office").performClick()

            onNodeWithText("Office").assertIsSelected()
            onNodeWithContentDescription("Coarse").assertTextEquals("4")
        }

    @Test
    fun `given a suggestion when used then it is filled in and no longer offered`() =
        runComposeUiTest {
            showForm(start = nudgedStart)
            onNodeWithContentDescription("Grind").assertTextEquals("14")
            onNodeWithText("Suggested: 13").assertIsDisplayed()

            onNodeWithText("Use").performClick()

            onNodeWithContentDescription("Grind").assertTextEquals("13")
            onNodeWithText("Suggested", substring = true).assertDoesNotExist()
            onNodeWithText("Use").assertDoesNotExist()
        }

    @Test
    fun `given a suggestion for two dials when used then only the fine one moves`() =
        runComposeUiTest {
            showForm(twoDialForm, nudgedStart)
            onNodeWithText("Suggested: 4 / 7.5").performScrollTo().assertIsDisplayed()

            onNodeWithText("Use").performClick()

            onNodeWithContentDescription("Coarse").assertTextEquals("4")
            onNodeWithContentDescription("Fine").assertTextEquals("7.5")
        }

    @Test
    fun `given no suggestion when shown then none is offered`() = runComposeUiTest {
        showForm()

        onNodeWithText("Suggested", substring = true).assertDoesNotExist()
    }

    @Test
    fun `given a save that runs when shown then the suggestion cannot be used`() =
        runComposeUiTest {
            show(LogBrewUiState.Content(nudgedStart, sampleForm, isSaving = true))

            onNodeWithText("Use").assertIsNotEnabled()
        }

    @Test
    fun `given no grinder when shown then it says so and cannot be saved`() = runComposeUiTest {
        showForm(LogBrewForm(dose = "18"), sampleStart.with(grinders = emptyList()))

        onNodeWithText("You need a grinder", substring = true).assertIsDisplayed()
        onNodeWithContentDescription("Grind").assertDoesNotExist()
        onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `given dose and yield when shown then the ratio is there until one is cleared`() =
        runComposeUiTest {
            showForm()
            onNodeWithText("1:2.0").assertExists()

            onNodeWithText("Dose").performScrollTo().performTextReplacement("")

            onNodeWithText("1:2.0").assertDoesNotExist()
            onNodeWithText("Save").assertIsNotEnabled()
        }

    @Test
    fun `given rating and score when tapped then they are chosen and tapped again cleared`() =
        runComposeUiTest {
            showForm(sampleForm.copy(rating = null, score = null))

            onNodeWithText("Sour").performScrollTo().performClick()
            onNodeWithContentDescription("3 of 5").performScrollTo().performClick()
            assertEquals(BrewRating.Sour to 3, form.rating to form.score)

            onNodeWithText("Sour").performScrollTo().performClick()
            onNodeWithContentDescription("3 of 5").performScrollTo().performClick()
            assertEquals(null to null, form.rating to form.score)
        }

    @Test
    fun `given the optional fields when typed in then they are kept as typed`() = runComposeUiTest {
        showForm(sampleForm.copy(yield = "", time = ""))

        onNodeWithText("Yield").performScrollTo().performTextInput("37,5")
        onNodeWithText("Time").performScrollTo().performTextInput("30")
        onNodeWithText("Taste tags").performScrollTo().performTextInput("lemon, plum")
        onNodeWithText("Notes").performScrollTo().performTextInput("Fast")
        waitForIdle()

        val expected =
            sampleForm.copy(
                yield = "37,5",
                time = "30",
                tasteTags = "lemon, plum",
                notes = "Fast",
            )
        assertEquals(expected, form)
    }

    @Test
    fun `given a valid form when save is tapped then the callback runs`() = runComposeUiTest {
        showForm()

        onNodeWithText("Save").performClick()

        assertEquals(1, saves)
    }

    @Test
    fun `given a save that runs when shown then there is progress in place of the button text`() =
        runComposeUiTest {
            show(LogBrewUiState.Content(sampleStart, sampleForm, isSaving = true))

            onNodeWithText("Save").assertDoesNotExist()
            onNodeWithContentDescription("Loading", useUnmergedTree = true).assertExists()
        }

    @Test
    fun `given a failed save when shown then the values stay and it can be tried again`() =
        runComposeUiTest {
            val failed = ErrorMessage.Unavailable
            show(LogBrewUiState.Content(sampleStart, sampleForm, saveError = failed))

            onNodeWithText("Can't reach the server").assertIsDisplayed()
            onNodeWithText("Your brew is not saved yet.").assertIsDisplayed()
            onNodeWithText("Log in").assertDoesNotExist()
            onNodeWithContentDescription("Grind").assertTextEquals("14")
            onNodeWithText("Save").assertIsEnabled()
        }

    @Test
    fun `given a rejected token when log in is tapped then the callback runs`() = runComposeUiTest {
        val rejected = ErrorMessage.LoginExpired
        show(LogBrewUiState.Content(sampleStart, sampleForm, saveError = rejected))

        onNodeWithText("Log in").performClick()

        assertEquals(1, logins)
    }

    @Test
    fun `given each load error when its action is tapped then the matching callback runs`() {
        val expected =
            mapOf(
                ErrorMessage.Unavailable to "Retry",
                ErrorMessage.LoginExpired to "Log in",
                ErrorMessage.BeanNotFound to "Go back",
            )
        expected.forEach { (error, action) ->
            runComposeUiTest {
                show(LogBrewUiState.Error(error))
                onNodeWithText(action).performClick()
            }
        }
        assertEquals(listOf(1, 1, 1), listOf(retries, logins, backs))
    }

    @Test
    fun `given a save that runs when shown then no field can be changed`() = runComposeUiTest {
        show(LogBrewUiState.Content(twoGrindersStart, sampleForm, isSaving = true))

        listOf("Grind", "Increase grind", "Decrease grind", "3 of 5").forEach {
            onNodeWithContentDescription(it).assertIsNotEnabled()
        }
        listOf("Office", "Add grinder", "Dose", "Yield", "Time", "Sour", "Taste tags", "Notes")
            .forEach {
                onNodeWithText(it).assertIsNotEnabled()
            }
    }

    @Test
    fun `given no, one or several grinders when add is tapped then the callback runs`() {
        val none = sampleStart.with(grinders = emptyList(), selectedGrinder = null)
        listOf(none, sampleStart, twoGrindersStart).forEach { start ->
            runComposeUiTest {
                showForm(if (start == none) LogBrewForm() else sampleForm, start)
                onNodeWithText("Add grinder").performClick()
            }
        }

        assertEquals(3, grinderAdds)
    }

    @Test
    fun `given a new grinder that failed to load when its action is tapped then it runs`() {
        listOf(ErrorMessage.Unavailable to "Retry", ErrorMessage.LoginExpired to "Log in")
            .forEach { (error, action) ->
                runComposeUiTest {
                    show(LogBrewUiState.Content(sampleStart, sampleForm, grinderError = error))
                    onNodeWithContentDescription("Grind").assertTextEquals("14")
                    onNodeWithText(action).performScrollTo().performClick()
                }
            }

        assertEquals(1 to 1, retries to logins)
    }

    @Test
    fun `given another method when chosen then the fields fit it`() = runComposeUiTest {
        val start =
            sampleStart.copy(
                methods =
                    listOf(
                        sampleStart.methods.first().copy(brewers = listOf(ownBambino)),
                        sampleStart.methods.last().copy(brewers = listOf(kettle)),
                    )
            )
        showForm(start = start)
        onNodeWithText("Espresso").assertIsSelected()
        onNodeWithText("Water").assertDoesNotExist()
        onNodeWithText("Sage the Bambino Plus").performScrollTo().performClick()
        onNodeWithText("Temperature").assertDoesNotExist()

        onNodeWithText("Pour-over").performScrollTo().performClick()
        onNodeWithText("Yield").assertDoesNotExist()
        onNodeWithText("Hario V60 02").performScrollTo().performClick().assertIsSelected()
        onNodeWithText("Water").performScrollTo().performTextInput("250")
        onNodeWithText("Temperature").performScrollTo().performTextInput("94")
        waitForIdle()

        assertEquals("250" to "94", form.water to form.temperature)
        onNodeWithText("Hario V60 02").performScrollTo().performClick()
        assertNull(form.brewerId)
    }

    @Test
    fun `given a recipe when shown then its name is there until another method is chosen`() =
        runComposeUiTest {
            showForm(sampleForm.copy(recipeName = "Classic espresso"))
            onNodeWithText("Recipe: Classic espresso").assertIsDisplayed()

            onNodeWithText("Pour-over").performClick()

            onNodeWithText("Recipe: Classic espresso").assertDoesNotExist()
        }

    @Test
    fun `given a brew whose gear was deleted when corrected then each is shown as deleted`() =
        runComposeUiTest {
            val made =
                minimalBrew.copy(
                    grinderId = UserGrinderId("sold"),
                    grind = GrindSetting(23.0),
                    methodId = MethodId("own"),
                    bagId = BagId("gone"),
                    brewerId = UserBrewerId("broken"),
                )
            val form =
                sampleForm.copy(
                    grinderId = UserGrinderId("sold"),
                    methodId = MethodId("own"),
                    bagId = BagId("gone"),
                    brewerId = UserBrewerId("broken"),
                )
            showForm(form, start = sampleStart.toCorrect(made))

            for (kind in listOf("bag", "method", "brewer", "grinder")) {
                onNodeWithText("Deleted $kind").performScrollTo().assertIsSelected()
            }
            onNodeWithText("23").performScrollTo().assertIsDisplayed()
            onNodeWithText("Sage the Smart Grinder Pro").performScrollTo().performClick()
            onNodeWithText("23").assertDoesNotExist()
        }
}
