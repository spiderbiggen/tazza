package com.spiderbiggen.tazza.presentation.recipes

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeSource
import com.spiderbiggen.tazza.presentation.preview.sampleBook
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
class RecipeListViewModelTest {
    private val source = FakeSource(sampleBook.right(), sampleBook)

    private fun TestScope.shown() =
        RecipeListViewModel({ source.stored }, source, MapRecipeListUiState()).also {
            show(it.state)
            advanceUntilIdle()
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given stored recipes when the server is slow or gone then they are shown`() = runTest {
        source.store(sampleBook)
        source.answer = DomainError.Unavailable().left()
        source.gate = CompletableDeferred()
        val viewModel = shown()
        assertIs<RecipeListUiState.Content>(viewModel.state.value)

        source.gate?.complete(Unit)
        advanceUntilIdle()
        assertIs<RecipeListUiState.Content>(viewModel.state.value)
    }

    @Test
    fun `given stored recipes when the login is rejected then that is said until a retry`() =
        runTest {
            source.store(sampleBook)
            source.answer = DomainError.Unauthorized.left()
            val viewModel = shown()
            assertEquals(
                RecipeListUiState.Error(ErrorMessage.LoginExpired),
                viewModel.state.value,
            )

            source.answer = sampleBook.right()
            viewModel.load()
            advanceUntilIdle()
            assertIs<RecipeListUiState.Content>(viewModel.state.value)
        }
}
