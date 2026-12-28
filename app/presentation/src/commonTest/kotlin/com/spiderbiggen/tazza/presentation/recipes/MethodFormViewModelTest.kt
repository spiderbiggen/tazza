package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeGear
import com.spiderbiggen.tazza.presentation.FakeRefresher
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.navigation.MethodFormKey
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MethodFormViewModelTest {
    private val moka = Method(MethodId("moka"), "Moka pot", MethodCategory.Other)
    private val gear = FakeGear().apply { ownMethods = listOf(moka).right() }
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()

    private fun TestScope.loaded(isNew: Boolean = false, id: MethodId = moka.id) =
        MethodFormViewModel(
                MethodFormKey(id, isNew),
                gear,
                auth,
                FakeRefresher(gear = gear),
                savedState,
                MapMethodFormUiState(),
            )
            .also {
                show(it.state)
                advanceUntilIdle()
            }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a new method when it has a name and a type then it is stored`() = runTest {
        val viewModel = loaded(isNew = true, id = MethodId("cold"))
        viewModel.save()
        viewModel.name.show(" Cold brew ")
        viewModel.save()
        viewModel.delete()
        assertTrue(viewModel.state.value.canEdit)

        viewModel.choose(MethodCategory.Immersion)
        viewModel.save()
        viewModel.choose(MethodCategory.Other)
        advanceUntilIdle()

        assertEquals(SendStatus.Done, viewModel.state.value.status)
        val added = Method(MethodId("cold"), "Cold brew", MethodCategory.Immersion)
        assertEquals(listOf(moka, added).right(), gear.ownMethods)
    }

    @Test
    fun `given a method when renamed and deleted then the stored one follows`() = runTest {
        val viewModel = loaded()
        assertEquals("Moka pot", viewModel.name.text.toString())
        viewModel.name.show("Bialetti")
        viewModel.save()
        advanceUntilIdle()
        assertEquals(listOf(moka.copy(name = "Bialetti")).right(), gear.ownMethods)

        val again = loaded()
        again.delete()
        advanceUntilIdle()
        assertEquals(emptyList<Method>().right(), gear.ownMethods)
    }

    @Test
    fun `given typed values when the app is ended then they are not loaded over`() = runTest {
        val viewModel = loaded()
        viewModel.name.show("Bialetti")
        viewModel.choose(MethodCategory.Espresso)
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        val restored = loaded()

        assertEquals("Bialetti", restored.name.text.toString())
        assertEquals(MethodCategory.Espresso, restored.state.value.category)
    }

    @Test
    fun `given a method that is gone when opened then it says so`() = runTest {
        val state = loaded(id = MethodId("gone")).state.value

        assertEquals(ErrorMessage.MethodNotFound, state.loadError)
        assertFalse(state.canEdit)
    }

    @Test
    fun `given an expired login when the user logs in then they can go on`() = runTest {
        gear.ownMethods = DomainError.Unauthorized.left()
        val viewModel = loaded()
        assertEquals(ErrorMessage.LoginExpired, viewModel.state.value.loadError)

        gear.ownMethods = listOf(moka).right()
        auth.login("barista", "secret", "phone")
        advanceUntilIdle()
        gear.saveResult = DomainError.Unauthorized.left()
        viewModel.save()
        advanceUntilIdle()
        assertEquals(
            SendStatus.Failed(ErrorMessage.LoginExpired),
            viewModel.state.value.status,
        )

        auth.login("barista", "secret", "phone")
        advanceUntilIdle()
        assertEquals(SendStatus.Idle, viewModel.state.value.status)
    }

    @Test
    fun `given newer values when the form is untouched then it follows and else it stays`() =
        runTest {
            val viewModel = loaded()
            gear.methodRows.change { listOf(moka.copy(name = "Newer")) }
            advanceUntilIdle()
            assertEquals("Newer", viewModel.name.text.toString())

            viewModel.choose(MethodCategory.Espresso)
            gear.methodRows.change { listOf(moka.copy(name = "Newest")) }
            advanceUntilIdle()
            assertEquals("Newer", viewModel.name.text.toString())
            assertEquals(MethodCategory.Espresso, viewModel.state.value.category)
        }
}
