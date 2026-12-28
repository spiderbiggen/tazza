package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.presentation.DeviceName
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the login screen shows, besides its text fields. */
internal data class LoginUiState(
    val canSubmit: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: ErrorMessage? = null,
    val isLoggedIn: Boolean = false,
)

/** Logs this device in as [deviceName]. */
internal class LoginViewModel(
    private val auth: AuthRepository,
    private val deviceName: DeviceName,
    private val savedState: SavedStateHandle,
    private val mapState: MapLoginUiState,
) : ViewModel() {
    val username = TextFieldState(savedState[USERNAME] ?: "")

    /** Never saved, because the system writes saved state to disk, nor logged. */
    val password = TextFieldState()

    private val isFilledIn = MutableStateFlow(false)
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<LoginUiState> = stateFrom(isFilledIn, status, current = ::current)

    init {
        viewModelScope.launch {
            snapshotFlow { username.text.toString() to password.text.isEmpty() }
                .collect { readFields() }
        }
    }

    /** Sends the login, unless a field is empty or a login is still running. */
    fun submit() {
        readFields()
        if (!current().canSubmit) return
        status.value = SendStatus.Sending
        // Keyboards like to add a space after a suggestion.
        val name = username.text.trim().toString()
        val secret = password.text.toString()
        viewModelScope.launch {
            auth.login(name, secret, deviceName.value).fold(::fail) {
                status.value = SendStatus.Done
            }
        }
    }

    private fun current() = mapState(isFilledIn.value, status.value)

    private fun readFields() {
        savedState[USERNAME] = username.text.toString()
        isFilledIn.value = username.text.isNotBlank() && password.text.isNotEmpty()
    }

    private fun fail(error: DomainError) {
        val isWrong = error == DomainError.Unauthorized
        if (isWrong) password.clearText()
        val message = if (isWrong) ErrorMessage.WrongCredentials else error.toErrorMessage()
        status.value = SendStatus.Failed(message)
        readFields()
    }

    private companion object {
        const val USERNAME = "username"
    }
}
