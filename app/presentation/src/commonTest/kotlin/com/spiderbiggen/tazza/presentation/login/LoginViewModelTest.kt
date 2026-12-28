package com.spiderbiggen.tazza.presentation.login

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.DeviceName
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.show
import com.spiderbiggen.tazza.presentation.shown
import com.spiderbiggen.tazza.presentation.type
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val auth = FakeAuthRepository(isLoggedIn = false)
    private val savedState = SavedStateHandle()

    private fun TestScope.viewModel(username: String = "barista", password: String = "pw") =
        LoginViewModel(auth, DeviceName("Pixel"), savedState, MapLoginUiState()).also {
            show(it.state)
            it.username.type(username)
            it.password.type(password)
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given valid credentials when submitted then the device is logged in`() = runTest {
        auth.latency = 1.seconds
        val viewModel = viewModel(username = "barista ")

        viewModel.submit()
        assertTrue(shown(viewModel.state).isSubmitting)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoggedIn)
        assertFalse(viewModel.state.value.isSubmitting)
        assertEquals(listOf(Triple("barista", "pw", "Pixel")), auth.attempts)
    }

    @Test
    fun `given wrong credentials when submitted then only the username is kept`() = runTest {
        auth.loginResult = DomainError.Unauthorized.left()
        val viewModel = viewModel()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(LoginUiState(error = ErrorMessage.WrongCredentials), viewModel.state.value)
        assertEquals("barista", viewModel.username.text.toString())
        assertEquals("", viewModel.password.text.toString())
    }

    @Test
    fun `given an unreachable server when submitted then the user can try again`() = runTest {
        auth.loginResult = DomainError.Unavailable().left()
        val viewModel = viewModel()
        viewModel.submit()
        advanceUntilIdle()
        assertEquals(ErrorMessage.Unavailable, viewModel.state.value.error)
        assertTrue(viewModel.state.value.canSubmit)

        auth.loginResult = Unit.right()
        auth.latency = 1.seconds
        viewModel.submit()
        assertEquals(null, shown(viewModel.state).error)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoggedIn)
    }

    @Test
    fun `given too many attempts when submitted then the fields are kept`() = runTest {
        auth.loginResult = DomainError.TooManyRequests.left()
        val viewModel = viewModel()

        viewModel.submit()
        advanceUntilIdle()

        assertEquals(ErrorMessage.TooManyAttempts, viewModel.state.value.error)
        assertEquals("pw", viewModel.password.text.toString())
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    fun `given an empty field when submitted then nothing is sent`() = runTest {
        listOf(viewModel(username = " "), viewModel(password = "")).forEach {
            it.submit()
            advanceUntilIdle()
            assertFalse(it.state.value.canSubmit)
        }
        assertEquals(emptyList(), auth.attempts)
    }

    @Test
    fun `given a running login when submitted again then it is sent once`() = runTest {
        val viewModel = viewModel()

        viewModel.submit()
        viewModel.submit()
        advanceUntilIdle()
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(1, auth.attempts.size)
    }

    @Test
    fun `given both fields when typed in then the login can be sent until one is cleared`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.canSubmit)

            viewModel.password.type("")
            advanceUntilIdle()

            assertFalse(viewModel.state.value.canSubmit)
        }

    @Test
    fun `given the app was ended when restored then the username is there and the password is not`() =
        runTest {
            viewModel()
            advanceUntilIdle()

            val restored = LoginViewModel(auth, DeviceName("Pixel"), savedState, MapLoginUiState())

            assertEquals("barista", restored.username.text.toString())
            assertEquals("", restored.password.text.toString())
            assertEquals(setOf("username"), savedState.keys())
        }
}
