package com.spiderbiggen.tazza.presentation.brews

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BrewDetailViewModelTest {
    private val stored = sampleStart.copy(brews = listOf(fullBrew, minimalBrew))
    private val source = FakeSource<BrewStart?>(stored.right(), null)
    private var start by source::answer

    private fun TestScope.loaded() =
        BrewDetailViewModel(
                minimalBrew.beanId,
                minimalBrew.id,
                { _, _ -> source.stored },
                source,
                MapBrewDetailUiState(),
            )
            .also {
                show(it.state)
                advanceUntilIdle()
            }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given several brews when loaded then it is the one with the id`() = runTest {
        assertEquals(minimalBrew, assertIs<BrewDetailUiState.Content>(loaded().state.value).brew)
    }

    @Test
    fun `given a brew that is gone when loaded then the screen says so`() = runTest {
        start = sampleStart.right()

        assertEquals(BrewDetailUiState.Error(ErrorMessage.BrewNotFound), loaded().state.value)
    }

    @Test
    fun `given an error when loaded again then the brew is shown`() = runTest {
        val brews = start
        start = DomainError.Unavailable().left()
        val viewModel = loaded()
        assertEquals(BrewDetailUiState.Error(ErrorMessage.Unavailable), viewModel.state.value)

        start = brews
        viewModel.load()
        advanceUntilIdle()

        assertIs<BrewDetailUiState.Content>(viewModel.state.value)
    }

    @Test
    fun `given a stored brew when the server is slow or gone then it is shown`() = runTest {
        source.store(stored)
        source.gate = CompletableDeferred()
        start = DomainError.Unavailable().left()
        val viewModel = loaded()
        assertIs<BrewDetailUiState.Content>(viewModel.state.value)

        source.gate?.complete(Unit)
        advanceUntilIdle()
        assertIs<BrewDetailUiState.Content>(viewModel.state.value)
    }

    @Test
    fun `given a brew of another device when it is not stored yet then the server is awaited`() =
        runTest {
            source.store(sampleStart)
            source.gate = CompletableDeferred()
            val viewModel = loaded()
            assertEquals(BrewDetailUiState.Loading, viewModel.state.value)

            source.gate?.complete(Unit)
            advanceUntilIdle()
            assertIs<BrewDetailUiState.Content>(viewModel.state.value)
        }
}
