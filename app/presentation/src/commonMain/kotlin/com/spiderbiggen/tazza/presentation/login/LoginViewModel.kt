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
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the login screen shows, besides its text fields. */
internal data class LoginUiState(
    val isFilledIn: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: ErrorMessage? = null,
    val isLoggedIn: Boolean = false,
) {
    val canSubmit: Boolean
        get() = isFilledIn && !isSubmitting && !isLoggedIn
}

/** Logs this device in as [deviceName]. */
internal class LoginViewModel(
    private val auth: AuthRepository,
    private val deviceName: DeviceName,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val username = TextFieldState(savedState[USERNAME] ?: "")

    /** Never saved, because the system writes saved state to disk, nor logged. */
    val password = TextFieldState()

    private val mutableState = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            snapshotFlow { username.text.toString() to password.text.isEmpty() }
                .collect { readFields() }
        }
    }

    /** Sends the login, unless a field is empty or a login is still running. */
    fun submit() {
        readFields()
        if (!state.value.canSubmit) return
        mutableState.update { it.copy(isSubmitting = true, error = null) }
        // Keyboards like to add a space after a suggestion.
        val name = username.text.trim().toString()
        val secret = password.text.toString()
        viewModelScope.launch {
            auth.login(name, secret, deviceName.value).fold(::fail) {
                mutableState.update { it.copy(isSubmitting = false, isLoggedIn = true) }
            }
        }
    }

    private fun readFields() {
        savedState[USERNAME] = username.text.toString()
        val isFilledIn = username.text.isNotBlank() && password.text.isNotEmpty()
        mutableState.update { it.copy(isFilledIn = isFilledIn) }
    }

    private fun fail(error: DomainError) {
        val isWrong = error == DomainError.Unauthorized
        if (isWrong) password.clearText()
        val message = if (isWrong) ErrorMessage.WrongCredentials else error.toErrorMessage()
        mutableState.update { it.copy(isSubmitting = false, error = message) }
        readFields()
    }

    private companion object {
        const val USERNAME = "username"
    }
}
