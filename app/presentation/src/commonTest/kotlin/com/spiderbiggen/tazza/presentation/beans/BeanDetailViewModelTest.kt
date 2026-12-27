package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBrewRepository
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.brews.MapBrewsUiState
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.finerNudge
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.twoDialNudge
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BeanDetailViewModelTest {
    private var result: Either<DomainError, BeanDetail> = completeDetail.right()
    private val requested = mutableListOf<BeanId>()

    private val auth = FakeAuthRepository()
    private val brewLog = FakeBrewRepository()
    private var nudge: GrindNudge? = null
    private val changes = CatalogChanges()

    private fun TestScope.viewModel() =
        BeanDetailViewModel(
                completeDetail.bean.id,
                { id ->
                    requested += id
                    delay(1.seconds)
                    result
                },
                auth,
                { id -> brewLog.getBrews(id).map { BeanBrews(it, nudge) } },
                changes,
                MapBeanDetailUiState(),
                MapBrewsUiState(),
            )
            .also { show(it.state) }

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
        assertEquals(BeanDetailUiState.Loading, shown(viewModel.state))
        advanceUntilIdle()

        assertEquals(BeanDetailUiState.Content(completeDetail), viewModel.state.value)
    }

    @Test
    fun `given a logged-out user when brews are loaded then none are requested`() = runTest {
        auth.isLoggedIn = false
        val viewModel = viewModel()

        show(viewModel.brews)
        advanceUntilIdle()

        assertEquals(BrewsUiState.LoggedOut, viewModel.brews.value)
        assertEquals(0, brewLog.loads)
    }

    @Test
    fun `given brews when loaded then they are shown in their order`() = runTest {
        brewLog.brews = listOf(fullBrew, minimalBrew).right()
        val viewModel = viewModel()

        show(viewModel.brews)
        advanceUntilIdle()

        val expected = BrewsUiState.Content(persistentListOf(fullBrew, minimalBrew))
        assertEquals(expected, viewModel.brews.value)
    }

    @Test
    fun `given a nudge when brews are loaded again then the new one replaces it`() = runTest {
        nudge = finerNudge
        val viewModel = viewModel()
        val shown = show(viewModel.brews)
        advanceUntilIdle()
        assertEquals(
            BrewsUiState.Content(persistentListOf(), finerNudge),
            viewModel.brews.value,
        )

        shown.cancel()
        advanceUntilIdle()
        brewLog.saveBrew(fullBrew)
        nudge = twoDialNudge
        show(viewModel.brews)
        advanceUntilIdle()

        assertEquals(
            BrewsUiState.Content(persistentListOf(fullBrew), twoDialNudge),
            viewModel.brews.value,
        )
    }

    @Test
    fun `given no brews when loaded then the content is empty`() = runTest {
        val viewModel = viewModel()

        show(viewModel.brews)
        advanceUntilIdle()

        assertEquals(BrewsUiState.Content(persistentListOf()), viewModel.brews.value)
    }

    @Test
    fun `given the brews fail when loaded then the bean stays and a retry shows them`() = runTest {
        brewLog.brews = DomainError.Unavailable().left()
        val viewModel = viewModel()
        show(viewModel.brews)
        advanceUntilIdle()
        assertEquals(BrewsUiState.Error(ErrorMessage.Unavailable), viewModel.brews.value)
        assertEquals(BeanDetailUiState.Content(completeDetail), viewModel.state.value)

        brewLog.brews = listOf(fullBrew).right()
        viewModel.loadBrews()
        advanceUntilIdle()

        assertEquals(BrewsUiState.Content(persistentListOf(fullBrew)), viewModel.brews.value)
    }

    @Test
    fun `given a rejected token when brews are loaded then a new login is asked for`() = runTest {
        brewLog.brews = DomainError.Unauthorized.left()
        val viewModel = viewModel()

        show(viewModel.brews)
        advanceUntilIdle()

        assertEquals(BrewsUiState.Error(ErrorMessage.LoginExpired), viewModel.brews.value)
    }

    @Test
    fun `given shown brews when shown again after saving then they stay until the new one is there`() =
        runTest {
            brewLog.brews = listOf(minimalBrew).right()
            val viewModel = viewModel()
            val shown = show(viewModel.brews)
            advanceUntilIdle()
            shown.cancel()
            advanceUntilIdle()

            brewLog.saveBrew(fullBrew)
            val states = mutableListOf<BrewsUiState>()
            val collecting = launch { viewModel.brews.collect { states += it } }
            advanceUntilIdle()
            collecting.cancel()

            val expected =
                listOf(
                    BrewsUiState.Content(persistentListOf(minimalBrew)),
                    BrewsUiState.Content(persistentListOf(fullBrew, minimalBrew)),
                )
            assertEquals<List<BrewsUiState>>(expected, states)
            assertEquals(1, requested.size)
        }

    @Test
    fun `given shown brews when collected again right away then they are not loaded again`() =
        runTest {
            val viewModel = viewModel()
            val shown = show(viewModel.brews)
            advanceUntilIdle()

            shown.cancel()
            show(viewModel.brews)
            advanceUntilIdle()

            assertEquals(1, brewLog.loads)
        }

    @Test
    fun `given a change in the catalog when it is announced then the bean loads in place`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            val corrected = completeDetail.copy(bean = completeDetail.bean.copy(process = "Honey"))
            result = corrected.right()

            changes.announce()
            runCurrent()
            assertTrue(viewModel.state.value is BeanDetailUiState.Content)
            advanceUntilIdle()

            assertEquals(BeanDetailUiState.Content(corrected), viewModel.state.value)
        }

    @Test
    fun `given each user when shown then only the creator and an admin may change the bean`() =
        runTest {
            val bean = completeDetail.bean.copy(createdBy = UserId("me"))
            result = completeDetail.copy(bean = bean).right()
            val creator = User(UserId("me"), "barista")
            val other = User(UserId("other"), "ben")
            val expected =
                mapOf(creator to true, other to false, other.copy(isAdmin = true) to true)
            expected.forEach { (user, canChange) ->
                auth.user = user
                val viewModel = viewModel()
                show(viewModel.canChange)
                advanceUntilIdle()
                assertEquals(canChange, viewModel.canChange.value, "$user")
            }
        }

    @Test
    fun `given a login while shown when it is the creator then the bean may be changed`() =
        runTest {
            auth.isLoggedIn = false
            result =
                completeDetail
                    .copy(bean = completeDetail.bean.copy(createdBy = auth.user.id))
                    .right()
            val viewModel = viewModel()
            show(viewModel.canChange)
            advanceUntilIdle()
            assertFalse(viewModel.canChange.value)

            auth.login("barista", "pw", "Pixel")
            advanceUntilIdle()

            assertTrue(viewModel.canChange.value)
        }
}
