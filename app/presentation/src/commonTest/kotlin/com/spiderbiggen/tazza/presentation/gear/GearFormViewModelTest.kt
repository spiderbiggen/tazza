package com.spiderbiggen.tazza.presentation.gear

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBrewerRepository
import com.spiderbiggen.tazza.presentation.FakeGear
import com.spiderbiggen.tazza.presentation.FakeRefresher
import com.spiderbiggen.tazza.presentation.components.Choices
import com.spiderbiggen.tazza.presentation.navigation.GearFormKey
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.bambinoPlus
import com.spiderbiggen.tazza.presentation.preview.sampleGearModels
import com.spiderbiggen.tazza.presentation.preview.sampleModels
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GearFormViewModelTest {
    private val gear = FakeGear(own = emptyList()).apply { models = sampleModels.right() }
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()
    private val id = UserGrinderId("new")
    private val now = Instant.parse("2026-12-24T08:00:00Z")
    private val stored =
        UserGrinder(
            UserGrinderId("old"),
            aliasedModel.id,
            "Kitchen",
            Instant.parse("2026-12-02T08:00:00Z"),
            "Burr at 6",
        )

    private val refresher = FakeRefresher(gear = gear)

    private fun TestScope.viewModel(
        key: GearFormKey = GearFormKey(GearKind.Grinder, id.value, true)
    ) =
        GearFormViewModel(
                key,
                GrinderStore(gear),
                auth,
                refresher,
                savedState,
                MapGearFormUiState(),
            ) {
                now
            }
            .also { show(it.state) }

    private fun TestScope.chosen() =
        viewModel().also {
            it.edit { form -> form.copy(modelId = aliasedModel.id.value) }
            advanceUntilIdle()
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given no model when saved then nothing is sent`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(Choices.Loaded(sampleGearModels), viewModel.state.value.models)

        viewModel.save()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.canSave)
        assertEquals(emptyList(), gear.attempts)
    }

    @Test
    fun `given only a model when saved twice then it is sent once and nothing else is set`() =
        runTest {
            val viewModel = chosen()

            viewModel.save()
            viewModel.save()
            advanceUntilIdle()

            assertEquals(listOf(UserGrinder(id, aliasedModel.id, null, null)), gear.attempts)
            assertTrue(viewModel.state.value.isDone)
        }

    @Test
    fun `given a nickname and notes when saved then they are sent trimmed`() = runTest {
        val viewModel = chosen()
        viewModel.texts.nickname.type(" Kitchen ")
        viewModel.texts.notes.type("Burr at 6")

        viewModel.save()
        advanceUntilIdle()

        val sent = gear.attempts.single()
        assertEquals("Kitchen" to "Burr at 6", sent.nickname to sent.notes)
    }

    @Test
    fun `given models that fail when retried then they load and the values are kept`() = runTest {
        gear.models = DomainError.Unavailable().left()
        val viewModel = viewModel()
        viewModel.texts.nickname.type("Kitchen")
        advanceUntilIdle()
        assertEquals(Choices.Failed(ErrorMessage.Unavailable), viewModel.state.value.models)

        gear.models = sampleModels.right()
        viewModel.load()
        advanceUntilIdle()

        assertEquals(Choices.Loaded(sampleGearModels), viewModel.state.value.models)
        assertEquals("Kitchen", viewModel.state.value.form.nickname)
    }

    @Test
    fun `given a failed save when tried again then the id is the same`() = runTest {
        val viewModel = chosen()
        gear.saveResult = DomainError.Unavailable().left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.Unavailable, viewModel.state.value.sendError)

        gear.saveResult = Unit.right()
        viewModel.texts.nickname.type("Kitchen")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(id, id), gear.attempts.map { it.id })
        assertEquals("Kitchen", gear.own.single().nickname)
    }

    @Test
    fun `given a rejected token when saving then values and error stay until a login`() = runTest {
        val viewModel = chosen()
        gear.saveResult = DomainError.Unauthorized.left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.state.value.sendError)

        auth.login("barista", "pw", "Pixel")
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.sendError)
        assertEquals(aliasedModel.id.value, viewModel.state.value.form.modelId)
    }

    @Test
    fun `given the app was ended when restored then the values are kept`() = runTest {
        val ended = chosen()
        ended.texts.nickname.type("Kitchen")
        advanceUntilIdle()

        val restored = viewModel()

        assertEquals(ended.state.value.form, restored.state.value.form)
        assertEquals("Kitchen", restored.texts.nickname.text.toString())
    }

    @Test
    fun `given a model in the key when created then it is chosen`() = runTest {
        val key = GearFormKey(GearKind.Grinder, id.value, true, aliasedModel.id.value)

        assertEquals(aliasedModel.id.value, viewModel(key).state.value.form.modelId)
    }

    @Test
    fun `given a model that is added meanwhile when shown again then it can be chosen`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.texts.nickname.type("Kitchen")
        val added = aliasedModel.copy(id = GrinderModelId("added"), name = "Added")

        gear.modelRows.change { listOf(aliasedModel, added) }
        advanceUntilIdle()

        val models = assertIs<Choices.Loaded<GearModel>>(viewModel.state.value.models)
        assertEquals(listOf("smart", "added"), models.items.map { it.id })
        assertEquals("Kitchen", viewModel.state.value.form.nickname)
    }

    @Test
    fun `given stored models when the server is slow or gone then they can be chosen`() = runTest {
        gear.modelRows.load()
        gear.models = DomainError.Unavailable().left()
        refresher.gate = CompletableDeferred()
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(Choices.Loaded(sampleGearModels), viewModel.state.value.models)

        refresher.gate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(Choices.Loaded(sampleGearModels), viewModel.state.value.models)
    }

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            gear.own = listOf(stored)
            val viewModel = existing()
            advanceUntilIdle()
            gear.ownRows.change { listOf(stored.copy(nickname = "Newer")) }
            advanceUntilIdle()
            assertEquals("Newer", viewModel.texts.nickname.text.toString())

            viewModel.texts.notes.type("Mine")
            advanceUntilIdle()
            gear.ownRows.change { listOf(stored.copy(nickname = "Newest")) }
            advanceUntilIdle()
            assertEquals("Newer", viewModel.texts.nickname.text.toString())
            assertEquals("Mine", viewModel.texts.notes.text.toString())
        }

    private fun TestScope.existing() =
        viewModel(GearFormKey(GearKind.Grinder, stored.id.value, false))

    @Test
    fun `given an own grinder when its nickname changes then the rest is stored as it was`() =
        runTest {
            gear.own = listOf(stored)
            val viewModel = existing()
            assertFalse(viewModel.state.value.canEdit)
            advanceUntilIdle()
            assertEquals("Kitchen", viewModel.texts.nickname.text.toString())
            assertEquals(stored.calibratedAt, viewModel.state.value.calibratedAt)
            val own = Choices.Loaded(persistentListOf(sampleGearModels.first()))
            assertEquals(own, viewModel.state.value.models)

            viewModel.texts.nickname.type("Office")
            viewModel.save()
            advanceUntilIdle()

            assertEquals(listOf(stored.copy(nickname = "Office")), gear.own)
        }

    @Test
    fun `given moved burrs when saved then the grinder is calibrated now`() = runTest {
        gear.own = listOf(stored)
        val viewModel = existing()
        advanceUntilIdle()

        viewModel.edit { it.copy(hasMovedBurrs = true) }
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(stored.copy(calibratedAt = now)), gear.own)
    }

    @Test
    fun `given a changed form when the app was ended then the stored values do not replace it`() =
        runTest {
            gear.own = listOf(stored)
            val ended = existing()
            advanceUntilIdle()
            ended.texts.nickname.type("")
            advanceUntilIdle()

            val restored = existing()
            advanceUntilIdle()

            assertEquals("", restored.state.value.form.nickname)
            assertEquals("Burr at 6", restored.texts.notes.text.toString())
        }

    @Test
    fun `given a grinder that is gone when opened then that is said and nothing is sent`() =
        runTest {
            gear.own = emptyList()
            val viewModel = existing()
            advanceUntilIdle()
            assertEquals(
                Choices.Failed(ErrorMessage.GearNotFound),
                viewModel.state.value.models,
            )

            viewModel.save()
            viewModel.delete()
            advanceUntilIdle()

            assertEquals(emptyList(), gear.attempts)
            assertFalse(viewModel.state.value.isDone)
        }

    @Test
    fun `given a grinder when deleted then it is gone unless that fails`() = runTest {
        gear.own = listOf(stored)
        val viewModel = existing()
        advanceUntilIdle()
        gear.saveResult = DomainError.Unavailable().left()
        viewModel.delete()
        advanceUntilIdle()
        assertEquals(ErrorMessage.Unavailable, viewModel.state.value.sendError)

        gear.saveResult = Unit.right()
        viewModel.delete()
        advanceUntilIdle()

        assertEquals(emptyList(), gear.own)
        assertTrue(viewModel.state.value.isDone)
    }

    @Test
    fun `given new gear when deleted then nothing happens`() = runTest {
        val viewModel = chosen()

        viewModel.delete()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isDone)
    }

    @Test
    fun `given a brewer when added and corrected then its fields are stored`() = runTest {
        val brewers = FakeBrewerRepository()
        fun form(isNew: Boolean) =
            GearFormViewModel(
                    GearFormKey(GearKind.Brewer, "b", isNew),
                    BrewerStore(brewers),
                    auth,
                    FakeRefresher(brewers = brewers),
                    SavedStateHandle(),
                    MapGearFormUiState(),
                )
                .also { show(it.state) }
        val adding = form(isNew = true)
        advanceUntilIdle()
        adding.edit { it.copy(modelId = bambinoPlus.id.value) }
        adding.save()
        advanceUntilIdle()
        val brewer = UserBrewer(UserBrewerId("b"), bambinoPlus.id)
        assertEquals(listOf(brewer), brewers.own)

        val correcting = form(isNew = false)
        advanceUntilIdle()
        correcting.texts.notes.type("54 mm")
        correcting.save()
        advanceUntilIdle()

        assertEquals(listOf(brewer.copy(notes = "54 mm")), brewers.own)
    }
}
