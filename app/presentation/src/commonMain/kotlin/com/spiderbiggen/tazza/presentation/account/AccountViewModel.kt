package com.spiderbiggen.tazza.presentation.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.flatMap
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.domain.repositories.ExportRepository
import com.spiderbiggen.tazza.domain.repositories.OfflineEditsRepository
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.afterLogin
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** How the logout went. */
internal enum class Logout {
    Running,
    Done,
    /** The device is logged out, but the server could not be told. */
    OnlyHere,
    /** The server could not be told, and the device cannot log out without it. */
    Failed,
}

internal data class AccountUiState(
    /** Null until it is known. */
    val username: String? = null,
    /** How many edits the server does not have yet. */
    val unsent: Int = 0,
    /** What is being saved now. */
    val exporting: ExportKind? = null,
    /** What was saved last. */
    val saved: ExportKind? = null,
    val exportError: ErrorMessage? = null,
    val logout: Logout? = null,
) {
    val isIdle: Boolean
        get() = exporting == null && (logout == null || logout == Logout.Failed)
}

/** Saves exports and logs out. */
internal class AccountViewModel(
    private val auth: AuthRepository,
    private val exports: ExportRepository,
    private val offline: OfflineEditsRepository,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> =
        combine(mutableState, offline.edits) { state, edits -> state.copy(unsent = edits.waiting) }
            .onStart { viewModelScope.launch { loadUser() } }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                AccountUiState(),
            )

    init {
        viewModelScope.launch {
            auth.logins.collect {
                mutableState.update {
                    it.copy(exportError = it.exportError.afterLogin())
                }
            }
        }
    }

    /** Without the server the name may not be known. The rest of the screen does not need it. */
    private suspend fun loadUser() {
        auth.getUser().onRight { user -> mutableState.update { it.copy(username = user.name) } }
    }

    /** The name to suggest for an export of this [kind]. */
    fun fileName(kind: ExportKind): String {
        val content =
            when (kind) {
                ExportKind.Everything -> "tazza"
                ExportKind.Brews -> "tazza-brews"
                ExportKind.Photos -> "tazza-photos"
            }
        return "$content-${currentDay()}.${kind.extension}"
    }

    /** Saves an export of this [kind] in [file]. Leaving the screen ends it. */
    fun export(kind: ExportKind, file: SavedFile) {
        if (!mutableState.value.isIdle) return
        mutableState.update { it.copy(exporting = kind, saved = null, exportError = null) }
        viewModelScope.launch {
            val error = save(kind, file)
            mutableState.update {
                it.copy(
                    exporting = null,
                    saved = kind.takeIf { error == null },
                    exportError = error,
                )
            }
        }
    }

    private suspend fun save(kind: ExportKind, file: SavedFile): ErrorMessage? {
        val writer = ExportWriter(file)
        var result: Either<DomainError, Unit>? = null
        try {
            // The server makes the export, so it needs the edits that it does not have yet.
            result = offline.send().flatMap { exports.export(kind, writer::write) }
        } finally {
            withContext(NonCancellable) { writer.close(isComplete = result?.isRight() == true) }
        }
        return if (writer.hasFailed) ErrorMessage.FileNotSaved
        else result.leftOrNull()?.toPersonalErrorMessage()
    }

    fun logout() {
        if (!mutableState.value.isIdle) return
        mutableState.update { it.copy(logout = Logout.Running) }
        viewModelScope.launch {
            val outcome =
                when {
                    auth.logout().isRight() -> Logout.Done
                    auth.isLoggedIn() -> Logout.Failed
                    else -> Logout.OnlyHere
                }
            mutableState.update {
                it.copy(logout = outcome)
            }
        }
    }
}

/** Remembers whether [file] was the problem, and not the server. */
private class ExportWriter(private val file: SavedFile) {
    var hasFailed = false
        private set

    suspend fun write(part: ByteArray) {
        try {
            file.write(part)
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            hasFailed = true
            throw e
        }
    }

    suspend fun close(isComplete: Boolean) {
        try {
            file.close(isComplete)
        } catch (@Suppress("TooGenericExceptionCaught", "SwallowedException") _: Exception) {
            hasFailed = true
        }
    }
}
