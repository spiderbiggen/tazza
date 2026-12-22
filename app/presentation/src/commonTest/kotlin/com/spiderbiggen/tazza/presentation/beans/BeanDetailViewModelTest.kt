package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BeanDetailViewModelTest {
    private var result: Either<DomainError, BeanDetail> = completeDetail.right()
    private val requested = mutableListOf<BeanId>()

    private fun viewModel() =
        BeanDetailViewModel(completeDetail.bean.id) { id ->
            requested += id
            result
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a bean when created then loading is followed by that bean`() = runTest {
        val viewModel = viewModel()
        assertEquals(BeanDetailUiState.Loading, viewModel.state.value)

        advanceUntilIdle()

        assertEquals(BeanDetailUiState.Content(completeDetail), viewModel.state.value)
        assertEquals(listOf(completeDetail.bean.id), requested)
    }

    @Test
    fun `given each error when loaded then the matching message is shown`() = runTest {
        val expected =
            mapOf(
                DomainError.NotFound to ErrorMessage.BeanNotFound,
                DomainError.Unavailable() to ErrorMessage.Unavailable,
                DomainError.Unexpected(IllegalStateException()) to ErrorMessage.Unknown,
            )
        expected.forEach { (error, message) ->
            result = error.left()
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(BeanDetailUiState.Error(message), viewModel.state.value)
        }
    }

    @Test
    fun `given an error when retried then loading is followed by the bean`() = runTest {
        result = DomainError.Unavailable().left()
        val viewModel = viewModel()
        advanceUntilIdle()

        result = completeDetail.right()
        viewModel.retry()
        assertEquals(BeanDetailUiState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(BeanDetailUiState.Content(completeDetail), viewModel.state.value)
    }
}
