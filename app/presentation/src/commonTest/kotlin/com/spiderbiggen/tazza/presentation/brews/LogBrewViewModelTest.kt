package com.spiderbiggen.tazza.presentation.brews

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBrewRepository
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.clear
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.espressoMethod
import com.spiderbiggen.tazza.presentation.preview.finerNudge
import com.spiderbiggen.tazza.presentation.preview.nudgedStart
import com.spiderbiggen.tazza.presentation.preview.oneDialGrinder
import com.spiderbiggen.tazza.presentation.preview.openBag
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.preview.twoGrindersStart
import com.spiderbiggen.tazza.presentation.preview.with
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LogBrewViewModelTest {
    private val source = FakeSource<BrewStart?>(sampleStart.right(), null)
    private var start by source::answer
    private val startedFrom = mutableListOf<BagId?>()
    private var attempts = 0
    private val brews = FakeBrewRepository()
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()
    private var plan: BrewPlan? = null
    private var brewId: BrewId? = null

    private fun viewModel() =
        LogBrewViewModel(
            BrewSource(completeBean.id, openBag.id, plan, brewId),
            { _, bagId ->
                startedFrom += bagId
                source.stored
            },
            source,
            brews,
            auth,
            savedState,
            MapLogBrewUiState(),
        ) {
            attempts++
            SaveAttempt(BrewId("id-$attempts"), Instant.fromEpochSeconds(attempts.toLong()))
        }

    private fun TestScope.loaded() =
        viewModel().also {
            show(it.state)
            advanceUntilIdle()
        }

    private val LogBrewViewModel.content
        get() = assertIs<LogBrewUiState.Content>(state.value)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a repeat brew when loaded then grind and dose are there and results are empty`() =
        runTest {
            val viewModel = viewModel()
            assertEquals(LogBrewUiState.Loading, viewModel.state.value)

            show(viewModel.state)
            advanceUntilIdle()

            val form =
                LogBrewForm(
                    UserGrinderId("one-dial"),
                    main = "14",
                    dose = "18",
                    isStarted = true,
                    methodId = espressoMethod.id,
                )
            assertEquals(
                LogBrewUiState.Content(sampleStart, form, canSave = true),
                viewModel.state.value,
            )
        }

    @Test
    fun `given a bag when loaded and saved then the brew is from it`() = runTest {
        start = sampleStart.copy(bags = listOf(openBag), selectedBag = openBag.id).right()
        val viewModel = loaded()
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf<BagId?>(openBag.id), startedFrom)
        assertEquals(openBag.id, brews.saved.single().bagId)
    }

    @Test
    fun `given a plan when loaded and saved then the brew is the planned one`() = runTest {
        plan =
            BrewPlan(
                MethodId("pour"),
                recipeId = RecipeId("everyday"),
                grinderId = UserGrinderId("one-dial"),
                main = 42.0,
                doseG = 15.0,
                targetG = 250.0,
            )
        val viewModel = loaded()
        viewModel.save()
        advanceUntilIdle()

        val brew = brews.saved.single()
        assertEquals("pour" to "everyday", brew.methodId.value to brew.recipeId?.value)
        assertEquals(listOf(42.0, 15.0, 250.0), listOf(brew.grind.main, brew.doseG, brew.waterG))
    }

    @Test
    fun `given each error when loaded then the matching message is shown`() = runTest {
        val expected =
            mapOf(
                DomainError.NotFound to ErrorMessage.BeanNotFound,
                DomainError.Unauthorized to ErrorMessage.LoginExpired,
                DomainError.Unavailable() to ErrorMessage.Unavailable,
                DomainError.Invalid("details") to ErrorMessage.Unknown,
            )
        expected.forEach { (error, message) ->
            start = error.left()
            assertEquals(LogBrewUiState.Error(message), loaded().state.value)
        }
    }

    @Test
    fun `given a rejected token when shown again after a login then the form loads`() = runTest {
        start = DomainError.Unauthorized.left()
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        assertEquals(LogBrewUiState.Error(ErrorMessage.LoginExpired), viewModel.state.value)

        shown.cancel()
        advanceUntilIdle()
        start = sampleStart.right()
        show(viewModel.state)
        advanceUntilIdle()

        assertEquals("14", viewModel.content.form.main)
    }

    @Test
    fun `given a changed form when shown again then it stays as it is`() = runTest {
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        viewModel.edit { it.copy(dose = "17") }

        shown.cancel()
        advanceUntilIdle()
        show(viewModel.state)
        advanceUntilIdle()

        assertEquals("17", viewModel.content.form.dose)
    }

    @Test
    fun `given an invalid form when saved then nothing is sent`() = runTest {
        val viewModel = loaded()
        viewModel.edit { it.copy(dose = "") }

        viewModel.save()
        advanceUntilIdle()

        assertFalse(viewModel.content.canSave)
        assertEquals(emptyList(), brews.saved)
    }

    @Test
    fun `given a valid form when saved twice in a row then it is sent once`() = runTest {
        val viewModel = loaded()

        viewModel.save()
        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.content.isDone)
        assertFalse(viewModel.content.isSaving)
        assertEquals(listOf(GrindSetting(14.0)), brews.saved.map(Brew::grind))
    }

    @Test
    fun `given a failed save when retried with another value then the id and time are the same`() =
        runTest {
            val viewModel = loaded()
            brews.saveResult = DomainError.Unavailable().left()
            viewModel.save()
            advanceUntilIdle()
            assertEquals(ErrorMessage.Unavailable, viewModel.content.saveError)
            assertEquals("18", viewModel.content.form.dose)

            brews.saveResult = Unit.right()
            viewModel.edit { it.copy(dose = "17") }
            viewModel.save()
            advanceUntilIdle()

            val (first, second) = brews.saved
            assertEquals(first.copy(doseG = 17.0), second)
            assertEquals(1, attempts)
            assertTrue(viewModel.content.isDone)
        }

    @Test
    fun `given a rejected token when saving then the values and error stay until a login`() =
        runTest {
            val viewModel = loaded()
            brews.saveResult = DomainError.Unauthorized.left()
            viewModel.edit { it.copy(yield = "36") }

            viewModel.save()
            advanceUntilIdle()
            assertEquals(ErrorMessage.LoginExpired, viewModel.content.saveError)

            auth.login("barista", "pw", "Pixel")
            advanceUntilIdle()
            assertEquals(null, viewModel.content.saveError)
            assertEquals("36", viewModel.content.form.yield)
        }

    @Test
    fun `given the app was ended after a failed save when restored then values and id are kept`() =
        runTest {
            brews.saveResult = DomainError.Unavailable().left()
            val ended = loaded()
            ended.edit { it.copy(main = "15", yield = "36") }
            ended.save()
            advanceUntilIdle()

            val restored = loaded()
            assertEquals(ended.content.form, restored.content.form)
            restored.save()
            advanceUntilIdle()

            assertEquals(brews.saved.first(), brews.saved.last())
            assertEquals(2, brews.saved.size)
        }

    @Test
    fun `given the default attempt when saved then the id is a version 7 uuid`() = runTest {
        val viewModel =
            LogBrewViewModel(
                BrewSource(completeBean.id, null),
                { _, _ -> source.stored },
                source,
                brews,
                auth,
                savedState,
                MapLogBrewUiState(),
            )
        show(viewModel.state)
        advanceUntilIdle()

        viewModel.save()
        advanceUntilIdle()

        assertEquals('7', brews.saved.single().id.value[VERSION_INDEX])
    }

    private val logged =
        Brew(
            id = BrewId("logged"),
            brewedAt = Instant.parse("2026-12-20T08:00:00Z"),
            beanId = completeBean.id,
            grinderId = UserGrinderId("one-dial"),
            methodId = espressoMethod.id,
            grind = GrindSetting(16.0),
            doseG = 17.5,
            yieldG = 35.0,
            timeS = 24.0,
            rating = BrewRating.Sour,
            score = 2,
            tasteTags = listOf("lemon", "tea"),
            notes = "Too fast",
            bagId = openBag.id,
            recipeId = RecipeId("classic"),
        )

    private fun correcting(brew: Brew = logged) {
        brewId = logged.id
        start = sampleStart.copy(bags = listOf(openBag), brews = listOf(brew)).right()
    }

    @Test
    fun `given a logged brew when it is corrected then only the change differs`() = runTest {
        correcting()
        val viewModel = loaded()
        assertTrue(viewModel.content.isCorrection)

        viewModel.edit { it.copy(rating = BrewRating.Balanced) }
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.content.isDone)
        assertEquals(listOf(logged.copy(rating = BrewRating.Balanced)), brews.saved)
        assertEquals(0, attempts)
    }

    @Test
    fun `given a logged brew when it is deleted then it is gone or the form says why`() = runTest {
        correcting()
        brews.brews = listOf(logged).right()
        brews.saveResult = DomainError.NotFound.left()
        val viewModel = loaded()
        viewModel.delete()
        advanceUntilIdle()
        assertEquals(ErrorMessage.BrewNotFound, viewModel.content.saveError)

        brews.saveResult = Unit.right()
        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.content.isDone)
        assertEquals(emptyList<Brew>().right(), brews.brews)
    }

    @Test
    fun `given a brew that is gone when loaded then the form says so`() = runTest {
        correcting(logged.copy(id = BrewId("other")))

        assertEquals(LogBrewUiState.Error(ErrorMessage.BrewNotFound), loaded().state.value)
    }

    @Test
    fun `given a brew whose gear was deleted when its notes change then all else is kept`() =
        runTest {
            val made =
                logged.copy(
                    grinderId = UserGrinderId("sold"),
                    grind = GrindSetting(4.0, 7.123456),
                    methodId = MethodId("own"),
                    bagId = BagId("deleted"),
                    brewerId = UserBrewerId("broken"),
                    yieldG = null,
                    waterG = 250.0,
                    waterTempC = 94.0,
                )
            correcting(made)
            val viewModel = loaded()

            viewModel.texts.notes.type("Good")
            viewModel.save()
            advanceUntilIdle()

            assertEquals(listOf(made.copy(notes = "Good")), brews.saved)
        }

    @Test
    fun `given a new brew when delete is asked then nothing happens`() = runTest {
        val viewModel = loaded()

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(viewModel.content.canEdit)
    }

    @Test
    fun `given a running save when edited then the form keeps what was sent`() = runTest {
        val viewModel = loaded()
        val sent = viewModel.content.form

        viewModel.save()
        viewModel.edit { it.copy(yield = "40") }
        advanceUntilIdle()
        assertFalse(viewModel.content.canEdit)
        viewModel.edit { it.copy(yield = "40") }

        assertEquals(sent.yield, viewModel.content.form.yield)
        assertEquals(null, brews.saved.single().yieldG)
    }

    @Test
    fun `given an unreachable server when saving then a login does not hide the error`() = runTest {
        val viewModel = loaded()
        brews.saveResult = DomainError.Unavailable().left()
        viewModel.save()
        advanceUntilIdle()

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()

        assertEquals(ErrorMessage.Unavailable, viewModel.content.saveError)
        assertTrue(viewModel.content.canEdit)
    }

    @Test
    fun `given typed texts when the app was ended then they are restored in form and fields`() =
        runTest {
            val ended = loaded()
            assertEquals("18", ended.texts.dose.text.toString())

            ended.texts.dose.type("17,5")
            ended.texts.notes.type("Fast")
            advanceUntilIdle()

            assertEquals("17,5" to "Fast", ended.content.form.run { dose to notes })
            val restored = loaded()
            assertEquals(ended.content.form, restored.content.form)
            assertEquals("17,5", restored.texts.dose.text.toString())
        }

    @Test
    fun `given a text typed right before saving when saved then it is sent`() = runTest {
        val viewModel = loaded()

        viewModel.texts.dose.type("17")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(17.0, brews.saved.single().doseG)
    }

    @Test
    fun `given a typed text when another value is edited right after then both are kept`() =
        runTest {
            val viewModel = loaded()

            viewModel.texts.dose.type("17")
            viewModel.edit { it.copy(main = "15") }
            advanceUntilIdle()

            assertEquals("17" to "15", viewModel.content.form.run { dose to main })
            assertEquals("15", viewModel.texts.main.text.toString())
        }

    @Test
    fun `given a running save when typed then the field shows what was sent`() = runTest {
        val viewModel = loaded()

        viewModel.save()
        viewModel.texts.dose.type("99")
        advanceUntilIdle()

        assertEquals("18", viewModel.texts.dose.text.toString())
        assertEquals(18.0, brews.saved.single().doseG)
    }

    @Test
    fun `given a suggestion when ignored then the last setting is stored`() = runTest {
        start = nudgedStart.right()
        val viewModel = loaded()

        viewModel.save()
        advanceUntilIdle()

        assertEquals(GrindSetting(14.0), brews.saved.single().grind)
    }

    @Test
    fun `given a taken suggestion when the app was ended then it is restored and stored`() =
        runTest {
            start = nudgedStart.right()
            val ended = loaded()
            ended.edit { it.withGrind(finerNudge.suggested) }
            assertEquals("13", ended.texts.main.text.toString())

            val restored = loaded()
            assertEquals(ended.content.form, restored.content.form)
            restored.save()
            advanceUntilIdle()

            assertEquals(GrindSetting(13.0), brews.saved.single().grind)
        }

    /** Leaves the shown form to add a grinder, and comes back when [start] is [after]. */
    private fun TestScope.addGrinder(
        viewModel: LogBrewViewModel,
        before: () -> Unit = {},
        after: (UserGrinderId) -> Either<DomainError, BrewStart>,
    ) {
        val shown = show(viewModel.state)
        advanceUntilIdle()
        before()
        val id = assertNotNull(viewModel.startAddingGrinder())
        assertEquals(id, viewModel.startAddingGrinder())
        shown.cancel()
        advanceUntilIdle()
        start = after(id)
        show(viewModel.state)
        advanceUntilIdle()
    }

    private fun BrewStart.withNew(id: UserGrinderId) =
        with(
            grinders =
                methods.first().grinders + oneDialGrinder.copy(id = id, grind = null, doseG = null)
        )

    private val noGrinder = sampleStart.with(grinders = emptyList(), selectedGrinder = null)

    @Test
    fun `given no grinder when one is added then it is chosen and what was typed is kept`() =
        runTest {
            start = noGrinder.right()
            val viewModel = viewModel()

            addGrinder(viewModel, { viewModel.texts.dose.type("18") }) {
                noGrinder.withNew(it).right()
            }

            val form = viewModel.content.form
            assertEquals("18", form.dose)
            assertEquals(
                viewModel.content.start.methods.first().grinders.single().id,
                form.grinderId,
            )
            assertEquals("", form.main)
        }

    @Test
    fun `given one or several grinders when another is added then the typed values are kept`() =
        runTest {
            listOf(sampleStart, twoGrindersStart).forEach { before ->
                savedState.clear()
                start = before.right()
                val viewModel = viewModel()
                val type = {
                    viewModel.texts.dose.type("17.5")
                    viewModel.texts.notes.type("Fast")
                }

                addGrinder(viewModel, type) { before.withNew(it).right() }

                val form = viewModel.content.form
                assertEquals(
                    viewModel.content.start.methods.first().grinders.last().id,
                    form.grinderId,
                )
                assertEquals(listOf("", "17.5", "Fast"), listOf(form.main, form.dose, form.notes))
                assertFalse(viewModel.content.canSave)
            }
        }

    @Test
    fun `given the user went back without saving when shown again then nothing changed`() =
        runTest {
            val viewModel = viewModel()
            var before: LogBrewUiState? = null

            addGrinder(viewModel, { before = viewModel.content }) { sampleStart.right() }

            assertEquals(before, viewModel.content)
        }

    @Test
    fun `given the new grinder cannot be loaded when retried then it is chosen`() = runTest {
        val viewModel = viewModel()
        var id: UserGrinderId? = null

        addGrinder(viewModel, { viewModel.edit { it.copy(yield = "36") } }) {
            id = it
            DomainError.Unavailable().left()
        }
        assertEquals(ErrorMessage.Unavailable, viewModel.content.grinderError)
        assertEquals("14" to "36", viewModel.content.form.run { main to yield })

        start = sampleStart.withNew(assertNotNull(id)).right()
        viewModel.load()
        advanceUntilIdle()

        assertEquals(null, viewModel.content.grinderError)
        assertEquals(id, viewModel.content.form.grinderId)
        assertEquals("36", viewModel.content.form.yield)
    }

    @Test
    fun `given the app was ended while adding a grinder when restored then it is chosen`() =
        runTest {
            val ended = loaded()
            ended.texts.notes.type("Fast")
            val id = assertNotNull(ended.startAddingGrinder())
            ended.viewModelScope.cancel()

            start = sampleStart.withNew(id).right()
            val restored = loaded()

            val form = restored.content.form
            assertEquals(
                listOf(id, "", "Fast"),
                listOf(form.grinderId, form.main, form.notes),
            )
            assertEquals(form, loaded().content.form)
        }

    private fun startWith(setting: Double) =
        sampleStart.with(
            grinders = listOf(oneDialGrinder.copy(grind = GrindSetting(setting), doseG = 18.0))
        )

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            val viewModel = loaded()
            source.store(startWith(12.0))
            advanceUntilIdle()
            assertEquals("12", viewModel.content.form.main)
            assertEquals("12", viewModel.texts.main.text.toString())

            viewModel.texts.dose.type("17")
            advanceUntilIdle()
            source.store(startWith(11.0))
            advanceUntilIdle()
            assertEquals("12" to "17", viewModel.content.form.run { main to dose })

            start = startWith(11.0).right()
            assertEquals("12" to "17", loaded().content.form.run { main to dose })
        }

    @Test
    fun `given an untouched form when the app was ended then it takes over newer values`() =
        runTest {
            loaded()
            start = startWith(12.0).right()

            assertEquals("12", loaded().content.form.main)
        }

    @Test
    fun `given a running save when newer values arrive then the form keeps what was sent`() =
        runTest {
            val viewModel = loaded()
            viewModel.save()
            source.store(startWith(12.0))
            advanceUntilIdle()

            assertTrue(viewModel.content.isDone)
            assertEquals("14", viewModel.content.form.main)
        }

    @Test
    fun `given stored values when the server is slow or gone then the form is there`() = runTest {
        source.store(sampleStart)
        start = DomainError.Unavailable().left()
        source.gate = CompletableDeferred()
        val viewModel = loaded()
        assertTrue(viewModel.content.canSave)

        source.gate?.complete(Unit)
        advanceUntilIdle()
        assertTrue(viewModel.content.canSave)
    }

    private companion object {
        const val VERSION_INDEX = 14
    }
}
