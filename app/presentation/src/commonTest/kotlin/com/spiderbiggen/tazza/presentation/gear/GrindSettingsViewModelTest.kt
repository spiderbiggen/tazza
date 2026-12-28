package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.models.UsualGrind
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeGear
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.preview.espressoMethod
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GrindSettingsViewModelTest {
    private val now = Instant.parse("2026-12-24T08:00:00Z")
    private val gear = FakeGear()
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()
    private val source = FakeSource(sampleHome.right(), sampleHome)
    private var home by source::answer

    private fun TestScope.viewModel(id: String = "kitchen") =
        GrindSettingsViewModel(
                UserGrinderId(id),
                { source.stored },
                source,
                gear,
                auth,
                savedState,
                MapGrindSettingsUiState(),
            ) {
                now
            }
            .also { show(it.state) }

    private val GrindSettingsViewModel.content
        get() = assertIs<GrindSettingsUiState.Content>(state.value)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given no settings when one is set and saved then it starts in the range`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        val (espresso, pour) = viewModel.content.form.fields
        assertFalse(espresso.isSet)

        pour.set()
        gear.latency = 1.seconds
        viewModel.save()
        runCurrent()
        assertFalse(viewModel.content.canEdit)
        advanceUntilIdle()

        assertTrue(viewModel.content.isDone)
        assertEquals(
            listOf(GrindReference(pourOverMethod.id, GrindSetting(42.0), now)),
            gear.references,
        )
    }

    @Test
    fun `given two dials when one is wrong then nothing is saved`() = runTest {
        val viewModel = viewModel("two")
        advanceUntilIdle()
        val field = viewModel.content.form.fields.first()
        field.set()
        assertTrue(viewModel.content.form.isValid)

        field.fine.show("9.5")
        viewModel.save()
        advanceUntilIdle()

        assertFalse(viewModel.content.form.isValid)
        assertEquals(emptyList(), gear.references)

        field.remove()
        assertTrue(viewModel.content.form.isValid)
    }

    @Test
    fun `given offsets when one is changed then the others stay and the dial ends`() = runTest {
        val finished = BeanId("finished")
        val stored =
            GrindReference(espressoMethod.id, GrindSetting(3.0), now, mapOf(finished to 4.0))
        home =
            sampleHome.copy(references = mapOf(UserGrinderId("kitchen") to listOf(stored))).right()
        val viewModel = viewModel()
        advanceUntilIdle()
        val bean = viewModel.content.form.settings.beans.first().id
        val field = viewModel.content.form.fields.first()
        val lowest = viewModel.content.form.settings.own.model.main.min

        generateSequence { field.nextOffset(bean, -1) }.forEach { field.setOffset(bean, it) }
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        val restored = viewModel()
        advanceUntilIdle()
        restored.save()
        advanceUntilIdle()

        val offsets = mapOf(finished to 4.0, bean to lowest - 3.0)
        assertEquals(listOf(stored.copy(beanOffsets = offsets)), gear.references)

        field.setOffset(bean, 0.0)
        assertEquals(mapOf(finished to 4.0), field.usual?.beanOffsets)
        field.main.show("")
        assertEquals(null, field.nextOffset(bean, 1))
    }

    @Test
    fun `given typed settings when the app is ended then they are still there`() = runTest {
        val stored = GrindReference(espressoMethod.id, GrindSetting(12.0), now)
        home =
            sampleHome.copy(references = mapOf(UserGrinderId("kitchen") to listOf(stored))).right()
        val viewModel = viewModel()
        advanceUntilIdle()
        val (espresso, pour) = viewModel.content.form.fields
        assertEquals("12", espresso.main.text.toString())
        espresso.remove()
        pour.set()
        pour.main.show("41")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        val restored = viewModel()
        advanceUntilIdle()

        assertEquals(
            mapOf(pourOverMethod.id to UsualGrind(GrindSetting(41.0))),
            restored.content.form.usual,
        )
    }

    @Test
    fun `given an expired login when the user logs in then they can go on`() = runTest {
        home = DomainError.Unauthorized.left()
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(GrindSettingsUiState.Error(ErrorMessage.LoginExpired), viewModel.state.value)

        home = sampleHome.right()
        auth.login("barista", "secret", "phone")
        advanceUntilIdle()
        gear.saveResult = DomainError.Unauthorized.left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(ErrorMessage.LoginExpired, viewModel.content.sendError)

        auth.login("barista", "secret", "phone")
        advanceUntilIdle()
        assertEquals(null, viewModel.content.sendError)
        assertTrue(viewModel.content.canEdit)
    }

    @Test
    fun `given a grinder that is gone when loaded then it says so`() = runTest {
        val viewModel = viewModel("gone")
        advanceUntilIdle()

        assertEquals(GrindSettingsUiState.Error(ErrorMessage.GearNotFound), viewModel.state.value)
    }

    private fun homeWith(setting: Double) =
        sampleHome.copy(
            references =
                mapOf(
                    UserGrinderId("kitchen") to
                        listOf(GrindReference(espressoMethod.id, GrindSetting(setting), now))
                )
        )

    @Test
    fun `given newer settings when the form is untouched then it follows and else it stays`() =
        runTest {
            home = homeWith(12.0).right()
            val viewModel = viewModel()
            advanceUntilIdle()
            source.store(homeWith(13.0))
            advanceUntilIdle()
            val field = viewModel.content.form.fields.first()
            assertEquals("13", field.main.text.toString())

            field.main.show("11")
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            source.store(homeWith(14.0))
            advanceUntilIdle()
            assertEquals("11", viewModel.content.form.fields.first().main.text.toString())

            home = homeWith(14.0).right()
            val restored = viewModel()
            advanceUntilIdle()
            assertEquals("11", restored.content.form.fields.first().main.text.toString())
        }
}
