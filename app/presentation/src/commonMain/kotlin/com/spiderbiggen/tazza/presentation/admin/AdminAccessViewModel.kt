package com.spiderbiggen.tazza.presentation.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.left
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.stateFrom
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
internal class AdminAccessViewModel(
    private val auth: AuthRepository,
    private val mapAccess: MapAdminAccess,
) : ViewModel() {
    private val user = MutableStateFlow<Either<DomainError, User>?>(null)
    private val attempt = MutableStateFlow(0)
    val access: StateFlow<AdminAccess> =
        stateFrom(user, attempt) { mapAccess(user.value, attempt.value) }

    private var checking: Job? = null

    init {
        check()
        viewModelScope.launch { auth.logins.collect { check() } }
    }

    fun check() {
        checking?.cancel()
        checking = viewModelScope.launch {
            val found = if (auth.isLoggedIn()) auth.getUser() else DomainError.Unauthorized.left()
            if (found.leftOrNull() == DomainError.Unauthorized) attempt.value++
            user.value = found
        }
    }

    fun logout() {
        viewModelScope.launch {
            auth.logout()
            check()
        }
    }
}
