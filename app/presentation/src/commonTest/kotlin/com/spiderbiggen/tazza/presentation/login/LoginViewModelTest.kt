package com.spiderbiggen.tazza.presentation.login

import androidx.lifecycle.SavedStateHandle
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.DeviceName
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val auth = FakeAuthRepository(isLoggedIn = false)
    private val savedState = SavedStateHandle()

    private fun viewModel(username: String = "barista", password: String = "pw") =
        LoginViewModel(auth, DeviceName("Pixel"), savedState).also {
            it.setUsername(username)
            it.setPassword(password)
        }

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given valid credentials when submitted then the device is logged in`() = runTest {
        val viewModel = viewModel(username = "barista ")

        viewModel.submit()
        assertTrue(viewModel.state.value.isSubmitting)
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

        val expected = LoginUiState("barista", error = ErrorMessage.WrongCredentials)
        assertEquals(expected, viewModel.state.value)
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
        viewModel.submit()
        assertEquals(null, viewModel.state.value.error)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoggedIn)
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
    fun `given a password when the state is printed then it is hidden`() {
        assertFalse("s3cret" in LoginUiState("barista", "s3cret").toString())
    }

    @Test
    fun `given the app was ended when restored then the username is there and the password is not`() {
        viewModel()

        val restored = LoginViewModel(auth, DeviceName("Pixel"), savedState)

        assertEquals(LoginUiState("barista"), restored.state.value)
        assertEquals(setOf("username"), savedState.keys())
    }
}
