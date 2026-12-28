package com.spiderbiggen.tazza.presentation.bags

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.preview.sampleBags
import com.spiderbiggen.tazza.presentation.preview.sampleToday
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
class BagListViewModelTest {
    private val source = FakeSource(sampleBags.right(), sampleBags)
    private var result by source::answer
    private val auth = FakeAuthRepository()

    private fun viewModel() =
        BagListViewModel(
            { source.stored },
            source,
            auth,
            MapBagListUiState(),
            { sampleToday },
        )

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given bags when shown then they are there with the day`() = runTest {
        val viewModel = viewModel()
        assertEquals(BagListUiState.Loading, viewModel.state.value)

        show(viewModel.state)
        advanceUntilIdle()

        assertEquals(BagListUiState.Content(sampleBags, sampleToday), viewModel.state.value)
    }

    @Test
    fun `given a logged-out user when shown then no bags are requested until the login`() =
        runTest {
            auth.isLoggedIn = false
            val viewModel = viewModel()
            val shown = show(viewModel.state)
            advanceUntilIdle()
            assertEquals(BagListUiState.LoggedOut to 0, viewModel.state.value to source.loads)

            shown.cancel()
            advanceUntilIdle()
            auth.isLoggedIn = true
            show(viewModel.state)
            advanceUntilIdle()

            assertEquals(BagListUiState.Content(sampleBags, sampleToday), viewModel.state.value)
        }

    @Test
    fun `given bags when shown again then they stay until the new ones are there`() = runTest {
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        shown.cancel()
        advanceUntilIdle()

        result = Bags(emptyList(), emptyList()).right()
        show(viewModel.state)
        assertEquals(BagListUiState.Content(sampleBags, sampleToday), viewModel.state.value)
        advanceUntilIdle()

        assertEquals(
            BagListUiState.Content(Bags(emptyList(), emptyList()), sampleToday),
            viewModel.state.value,
        )
    }

    @Test
    fun `given each error when loaded then the matching message is shown`() = runTest {
        val expected =
            mapOf(
                DomainError.Unauthorized to ErrorMessage.LoginExpired,
                DomainError.Unavailable() to ErrorMessage.Unavailable,
            )
        expected.forEach { (error, message) ->
            result = error.left()
            val viewModel = viewModel()
            show(viewModel.state)
            advanceUntilIdle()
            assertEquals(BagListUiState.Error(message), viewModel.state.value)
        }
    }

    @Test
    fun `given stored bags when the server is slow or gone then they are shown`() = runTest {
        source.store(sampleBags)
        source.gate = CompletableDeferred()
        val viewModel = viewModel()
        show(viewModel.state)
        advanceUntilIdle()
        val expected = BagListUiState.Content(sampleBags, sampleToday)
        assertEquals(expected, viewModel.state.value)

        result = DomainError.Unavailable().left()
        source.gate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(expected, viewModel.state.value)
    }
}
