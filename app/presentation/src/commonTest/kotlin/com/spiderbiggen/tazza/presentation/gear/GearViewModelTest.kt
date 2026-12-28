package com.spiderbiggen.tazza.presentation.gear

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.preview.sampleGear
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GearViewModelTest {
    private val source = FakeSource(sampleGear.right(), sampleGear)
    private var gear by source::answer
    private val auth = FakeAuthRepository()

    private fun viewModel() = GearViewModel({ source.stored }, source, auth, MapGearUiState())

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a logged-out user when they log in and return then the gear is loaded`() = runTest {
        auth.isLoggedIn = false
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        assertEquals(GearUiState.LoggedOut, viewModel.state.value)
        assertEquals(0, source.loads)

        shown.cancel()
        advanceUntilIdle()
        auth.isLoggedIn = true
        show(viewModel.state)
        advanceUntilIdle()

        assertEquals(GearUiState.Content(sampleGear), viewModel.state.value)
    }

    @Test
    fun `given shown gear when the screen returns then it is loaded again`() = runTest {
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()

        shown.cancel()
        advanceUntilIdle()
        val changed = sampleGear.copy(brewers = emptyList())
        gear = changed.right()
        show(viewModel.state)
        advanceUntilIdle()

        assertEquals(GearUiState.Content(changed), viewModel.state.value)
    }

    @Test
    fun `given a failure when retried then the gear is shown`() = runTest {
        gear = DomainError.Unauthorized.left()
        val viewModel = viewModel()
        show(viewModel.state)
        advanceUntilIdle()
        assertEquals(GearUiState.Error(ErrorMessage.LoginExpired), viewModel.state.value)

        gear = sampleGear.right()
        viewModel.load()
        advanceUntilIdle()

        assertEquals(GearUiState.Content(sampleGear), viewModel.state.value)
    }

    @Test
    fun `given stored gear when the server is slow or gone then it is shown`() = runTest {
        source.store(sampleGear)
        source.gate = CompletableDeferred()
        val viewModel = viewModel()
        show(viewModel.state)
        advanceUntilIdle()
        assertEquals(GearUiState.Content(sampleGear), viewModel.state.value)

        gear = DomainError.Unavailable().left()
        source.gate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(GearUiState.Content(sampleGear), viewModel.state.value)
    }
}
