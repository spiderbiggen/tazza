package com.spiderbiggen.tazza.presentation.brews

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.sampleStart
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
    private var start: Either<DomainError, BrewStart> =
        sampleStart.copy(brews = listOf(fullBrew, minimalBrew)).right()

    private fun TestScope.loaded() =
        BrewDetailViewModel(
                minimalBrew.beanId,
                minimalBrew.id,
                { _, _ -> start },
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
}
