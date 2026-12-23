package com.spiderbiggen.tazza.presentation.bags

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.BagDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeBagRepository
import com.spiderbiggen.tazza.presentation.preview.finishedBag
import com.spiderbiggen.tazza.presentation.preview.finishedDetail
import com.spiderbiggen.tazza.presentation.preview.openBag
import com.spiderbiggen.tazza.presentation.preview.openDetail
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
class BagDetailViewModelTest {
    private var result: Either<DomainError, BagDetail> = openDetail.right()
    private val bags = FakeBagRepository()

    private fun TestScope.loaded(bag: Bag = openBag) =
        BagDetailViewModel(bag.id, { result }, bags) { sampleToday }
            .also {
                show(it.state)
                advanceUntilIdle()
            }

    private val BagDetailViewModel.content
        get() = assertIs<BagDetailUiState.Content>(state.value)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given each error when loaded then the matching message is shown`() = runTest {
        val expected =
            mapOf(
                DomainError.NotFound to ErrorMessage.BagNotFound,
                DomainError.Unauthorized to ErrorMessage.LoginExpired,
                DomainError.Unavailable() to ErrorMessage.Unavailable,
            )
        expected.forEach { (error, message) ->
            result = error.left()
            assertEquals(BagDetailUiState.Error(message), loaded().state.value)
        }
    }

    @Test
    fun `given an open bag when finished then it is stored as finished today`() = runTest {
        val viewModel = loaded()

        viewModel.toggleFinished()
        viewModel.toggleFinished()
        advanceUntilIdle()

        val finished = openBag.copy(finishedOn = sampleToday)
        assertEquals(listOf(finished), bags.saved)
        assertEquals(finished, viewModel.content.detail.bag)
        assertTrue(viewModel.content.canChange)
    }

    @Test
    fun `given a finished bag when reopened then only the finish date is gone`() = runTest {
        result = finishedDetail.right()
        val viewModel = loaded(finishedBag)

        viewModel.toggleFinished()
        advanceUntilIdle()

        assertEquals(listOf(finishedBag.copy(finishedOn = null)), bags.saved)
    }

    @Test
    fun `given a failure when finished then the bag is still open and can be tried again`() =
        runTest {
            bags.changeResult = DomainError.Unavailable().left()
            val viewModel = loaded()
            viewModel.toggleFinished()
            advanceUntilIdle()
            assertEquals(ErrorMessage.Unavailable, viewModel.content.changeError)
            assertEquals(openBag, viewModel.content.detail.bag)

            bags.changeResult = Unit.right()
            viewModel.toggleFinished()
            advanceUntilIdle()

            assertEquals(null, viewModel.content.changeError)
            assertTrue(viewModel.content.detail.bag.isFinished)
        }

    @Test
    fun `given a bag when deleted then nothing else can be done with it`() = runTest {
        val viewModel = loaded()

        viewModel.delete()
        advanceUntilIdle()
        viewModel.toggleFinished()
        viewModel.load()
        advanceUntilIdle()

        assertTrue(viewModel.content.isDeleted)
        assertEquals(listOf(openBag.id), bags.deleted)
        assertEquals(emptyList(), bags.saved)
    }

    @Test
    fun `given a bag that is gone when deleted then that is said`() = runTest {
        bags.changeResult = DomainError.NotFound.left()
        val viewModel = loaded()

        viewModel.delete()
        advanceUntilIdle()

        assertEquals(ErrorMessage.BagNotFound, viewModel.content.changeError)
    }
}
