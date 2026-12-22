package com.spiderbiggen.tazza.presentation.login

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.presentation.DeviceName
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the login screen shows. [toString] hides the password so it cannot be logged. */
internal data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val error: ErrorMessage? = null,
    val isLoggedIn: Boolean = false,
) {
    val canSubmit: Boolean
        get() = username.isNotBlank() && password.isNotEmpty() && !isSubmitting && !isLoggedIn

    override fun toString(): String =
        "LoginUiState(username=$username, password=<redacted>, isSubmitting=$isSubmitting, " +
            "error=$error, isLoggedIn=$isLoggedIn)"
}

/** Logs this device in as [deviceName]. */
internal class LoginViewModel(
    private val auth: AuthRepository,
    private val deviceName: DeviceName,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    // Only the username is saved: the system writes saved state to disk.
    private val mutableState = MutableStateFlow(LoginUiState(username = savedState[USERNAME] ?: ""))
    val state: StateFlow<LoginUiState> = mutableState.asStateFlow()

    fun setUsername(username: String) {
        savedState[USERNAME] = username
        mutableState.update { it.copy(username = username) }
    }

    fun setPassword(password: String) = mutableState.update { it.copy(password = password) }

    /** Sends the login, unless a field is empty or a login is still running. */
    fun submit() {
        val sent = state.value
        if (!sent.canSubmit) return
        mutableState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            // Keyboards like to add a space after a suggestion.
            val result = auth.login(sent.username.trim(), sent.password, deviceName.value)
            mutableState.update { state ->
                result
                    .fold({ state.failed(it) }, { state.copy(isLoggedIn = true) })
                    .copy(isSubmitting = false)
            }
        }
    }

    private companion object {
        const val USERNAME = "username"
    }
}

private fun LoginUiState.failed(error: DomainError): LoginUiState =
    if (error == DomainError.Unauthorized) {
        copy(error = ErrorMessage.WrongCredentials, password = "")
    } else {
        copy(error = error.toErrorMessage())
    }
