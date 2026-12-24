package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBeanRepository
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleBeans
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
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
class BeanListViewModelTest {
    private var result: Either<DomainError, List<BeanWithRoaster>> = sampleBeans.right()
    private var loads = 0

    private val beans = FakeBeanRepository()

    /** Holds a load back until it is completed, when set. */
    private var gate: CompletableDeferred<Unit>? = null

    private fun viewModel() =
        BeanListViewModel(
            {
                loads++
                gate?.await()
                result
            },
            beans,
            FakeAuthRepository(),
        )

    private fun TestScope.shown() = viewModel().also { show(it.state) }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given beans when created then loading is followed by the beans`() = runTest {
        val viewModel = shown()
        assertEquals(BeanListUiState.Loading, viewModel.state.value)

        advanceUntilIdle()

        assertEquals(BeanListUiState.Content(sampleBeans.toImmutableList()), viewModel.state.value)
    }

    @Test
    fun `given no beans when loaded then the content is empty and not an error`() = runTest {
        result = emptyList<BeanWithRoaster>().right()
        val viewModel = shown()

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
            val viewModel = shown()
            advanceUntilIdle()
            assertEquals(BeanListUiState.Error(message), viewModel.state.value)
        }
    }

    @Test
    fun `given an error when retried then loading is followed by the beans`() = runTest {
        result = DomainError.Unavailable().left()
        val viewModel = shown()
        advanceUntilIdle()

        result = sampleBeans.right()
        val held = CompletableDeferred<Unit>().also { gate = it }
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(BeanListUiState.Loading, viewModel.state.value)
        held.complete(Unit)
        advanceUntilIdle()

        assertEquals(BeanListUiState.Content(sampleBeans.toImmutableList()), viewModel.state.value)
    }

    @Test
    fun `given a running load when retried then no second load starts`() = runTest {
        val viewModel = shown()

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(1, loads)
    }

    private val before = BeanListUiState.Content(sampleBeans.take(1).toImmutableList())
    private val after = BeanListUiState.Content(sampleBeans.toImmutableList())

    @Test
    fun `given a list when a bean is saved then it is updated without a loading state`() = runTest {
        result = sampleBeans.take(1).right()
        val viewModel = shown()
        advanceUntilIdle()

        result = sampleBeans.right()
        val held = CompletableDeferred<Unit>().also { gate = it }
        beans.saveBean(nameOnlyBean)
        advanceUntilIdle()
        assertEquals(before, viewModel.state.value)

        held.complete(Unit)
        advanceUntilIdle()
        assertEquals(after, viewModel.state.value)
    }

    @Test
    fun `given an update that failed when shown again then it is repeated once`() = runTest {
        result = sampleBeans.take(1).right()
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        shown.cancel()
        advanceUntilIdle()

        result = DomainError.Unavailable().left()
        beans.saveBean(nameOnlyBean)
        advanceUntilIdle()
        assertEquals(2, loads)

        result = sampleBeans.right()
        val shownAgain = show(viewModel.state)
        assertEquals(before, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(after, viewModel.state.value)

        shownAgain.cancel()
        advanceUntilIdle()
        show(viewModel.state)
        advanceUntilIdle()
        assertEquals(3, loads)
    }

    @Test
    fun `given a first load that runs when a bean is saved then the list is loaded after it`() =
        runTest {
            result = sampleBeans.take(1).right()
            gate = CompletableDeferred()
            val viewModel = shown()
            advanceUntilIdle()

            gate = null
            result = sampleBeans.right()
            beans.saveBean(nameOnlyBean)
            advanceUntilIdle()

            assertEquals(after, viewModel.state.value)
        }
}
