package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.sampleBeans
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BeanListViewModelTest {
    private var result: Either<DomainError, List<BeanWithRoaster>> = sampleBeans.right()
    private var loads = 0

    private fun viewModel() = BeanListViewModel {
        loads++
        result
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given beans when created then loading is followed by the beans`() = runTest {
        val viewModel = viewModel()
        assertEquals(BeanListUiState.Loading, viewModel.state.value)

        advanceUntilIdle()

        assertEquals(BeanListUiState.Content(sampleBeans.toImmutableList()), viewModel.state.value)
    }

    @Test
    fun `given no beans when loaded then the content is empty and not an error`() = runTest {
        result = emptyList<BeanWithRoaster>().right()
        val viewModel = viewModel()

        advanceUntilIdle()

        assertEquals(BeanListUiState.Content(persistentListOf()), viewModel.state.value)
    }

    @Test
    fun `given each error when loaded then the matching message is shown`() = runTest {
        val expected =
            mapOf(
                DomainError.Unavailable() to ErrorMessage.Unavailable,
                DomainError.Unauthorized to ErrorMessage.Unknown,
                DomainError.Forbidden to ErrorMessage.Unknown,
                DomainError.NotFound to ErrorMessage.Unknown,
                DomainError.Invalid("details") to ErrorMessage.Unknown,
                DomainError.Unexpected(IllegalStateException()) to ErrorMessage.Unknown,
            )
        expected.forEach { (error, message) ->
            result = error.left()
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(BeanListUiState.Error(message), viewModel.state.value)
        }
    }

    @Test
    fun `given an error when retried then loading is followed by the beans`() = runTest {
        result = DomainError.Unavailable().left()
        val viewModel = viewModel()
        advanceUntilIdle()

        result = sampleBeans.right()
        viewModel.retry()
        assertEquals(BeanListUiState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(BeanListUiState.Content(sampleBeans.toImmutableList()), viewModel.state.value)
    }

    @Test
    fun `given a running load when retried then no second load starts`() = runTest {
        val viewModel = viewModel()

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(1, loads)
    }
}
