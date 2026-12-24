package com.spiderbiggen.tazza.presentation.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Whether the admin view can be used. */
internal sealed interface AdminAccess {
    data object Checking : AdminAccess

    /** Needs a login. Each [attempt] is one of its own, so nothing of the one before is left. */
    data class LoggedOut(val attempt: Int) : AdminAccess

    data class NotAdmin(val username: String) : AdminAccess

    data object Granted : AdminAccess

    data class Failed(val message: ErrorMessage) : AdminAccess
}

/**
 * Finds out who is logged in. This is only so that nobody ends up in a tool that they cannot use:
 * the server checks each change.
 */
internal class AdminAccessViewModel(private val auth: AuthRepository) : ViewModel() {
    private val mutableAccess = MutableStateFlow<AdminAccess>(AdminAccess.Checking)
    val access: StateFlow<AdminAccess> = mutableAccess.asStateFlow()

    private var attempts = 0
    private var checking: Job? = null

    init {
        check()
        viewModelScope.launch { auth.logins.collect { check() } }
    }

    fun check() {
        checking?.cancel()
        checking = viewModelScope.launch {
            if (!auth.isLoggedIn()) {
                mutableAccess.value = loggedOut()
                return@launch
            }
            mutableAccess.value =
                auth.getUser().fold(::failed) {
                    if (it.isAdmin) AdminAccess.Granted else AdminAccess.NotAdmin(it.name)
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            auth.logout()
            check()
        }
    }

    private fun failed(error: DomainError): AdminAccess =
        if (error == DomainError.Unauthorized) loggedOut()
        else AdminAccess.Failed(error.toErrorMessage())

    private fun loggedOut() = AdminAccess.LoggedOut(attempts++)
}
