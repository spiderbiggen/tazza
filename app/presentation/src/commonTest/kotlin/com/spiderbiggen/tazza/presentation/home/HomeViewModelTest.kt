package com.spiderbiggen.tazza.presentation.home

import androidx.lifecycle.SavedStateHandle
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.usecases.Home
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.brews.toPlan
import com.spiderbiggen.tazza.presentation.preview.espressoMethod
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleGear
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import com.spiderbiggen.tazza.presentation.show
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private var home: Either<DomainError, Home> = sampleHome.right()
    private var loads = 0
    private val auth = FakeAuthRepository()
    private val savedState = SavedStateHandle()

    private fun viewModel() =
        HomeViewModel({ home.also { loads++ } }, auth, savedState) { sampleToday }

    private fun HomeViewModel.recommendation() =
        assertIs<HomeUiState.Content>(state.value).recommendation

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given a logged-out user when they log in and return then everything is loaded`() =
        runTest {
            auth.isLoggedIn = false
            val viewModel = viewModel()
            val shown = show(viewModel.state)
            advanceUntilIdle()
            assertEquals(HomeUiState.LoggedOut, viewModel.state.value)
            assertEquals(0, loads)

            shown.cancel()
            advanceUntilIdle()
            auth.isLoggedIn = true
            show(viewModel.state)
            advanceUntilIdle()

            assertEquals("Classic espresso", viewModel.recommendation()?.recipe?.name)
        }

    @Test
    fun `given choices when made then nothing is loaded and they survive the end of the app`() =
        runTest {
            val viewModel = viewModel()
            show(viewModel.state)
            advanceUntilIdle()

            val grinder = sampleGear.grinders.last()
            viewModel.chooseBag(BagId("resting"))
            viewModel.chooseMethod(pourOverMethod.id)
            viewModel.chooseGrinder(grinder.grinder.id)
            advanceUntilIdle()
            assertEquals(1, loads)

            val restored = viewModel()
            show(restored.state)
            advanceUntilIdle()

            listOf(viewModel, restored).forEach {
                val found = it.recommendation()
                assertEquals(BagId("resting"), found?.bag?.bag?.id)
                assertEquals(pourOverMethod, found?.method)
                assertEquals(grinder, found?.grinder)
            }
        }

    @Test
    fun `given two brewers when one is chosen then the plan has it`() = runTest {
        val first = sampleGear.brewers.first()
        val second = first.copy(brewer = first.brewer.copy(id = UserBrewerId("second")))
        home = sampleHome.copy(gear = sampleGear.copy(brewers = listOf(first, second))).right()
        val viewModel = viewModel()
        show(viewModel.state)
        advanceUntilIdle()
        viewModel.chooseMethod(espressoMethod.id)

        viewModel.chooseBrewer(second.brewer.id)
        advanceUntilIdle()

        assertEquals("second", viewModel.recommendation()?.toPlan()?.brewerId)
    }

    @Test
    fun `given a chosen bag when it is gone on return then another one is shown`() = runTest {
        val viewModel = viewModel()
        val shown = show(viewModel.state)
        advanceUntilIdle()
        viewModel.chooseBag(BagId("resting"))

        shown.cancel()
        advanceUntilIdle()
        home = sampleHome.copy(bags = sampleHome.bags.take(1)).right()
        val again = show(viewModel.state)
        advanceUntilIdle()
        assertEquals(sampleHome.bags.first(), viewModel.recommendation()?.bag)

        again.cancel()
        advanceUntilIdle()
        home = sampleHome.copy(bags = emptyList()).right()
        show(viewModel.state)
        advanceUntilIdle()
        assertNull(viewModel.recommendation())
    }

    @Test
    fun `given a failure when retried then the recommendation is shown`() = runTest {
        home = DomainError.Unavailable().left()
        val viewModel = viewModel()
        show(viewModel.state)
        advanceUntilIdle()
        assertEquals(HomeUiState.Error(ErrorMessage.Unavailable), viewModel.state.value)

        home = sampleHome.right()
        viewModel.load()
        advanceUntilIdle()

        assertIs<HomeUiState.Content>(viewModel.state.value)
    }
}
