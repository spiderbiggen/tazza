package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.usecases.GetHome
import com.spiderbiggen.tazza.domain.usecases.grindSettings
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.afterLogin
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the screen with the grind settings of a grinder shows. */
internal sealed interface GrindSettingsUiState {
    data object Loading : GrindSettingsUiState

    data class Error(val message: ErrorMessage) : GrindSettingsUiState

    /** The [form], and [sendError] when it could not be stored. */
    data class Content(
        val form: GrindSettingsForm,
        val isSending: Boolean = false,
        val sendError: ErrorMessage? = null,
        val isDone: Boolean = false,
    ) : GrindSettingsUiState {
        val canEdit: Boolean
            get() = !isSending && !isDone
    }
}

/** The usual settings of the user's grinder with this [id]. */
internal class GrindSettingsViewModel(
    private val id: UserGrinderId,
    private val getHome: GetHome,
    private val grinders: GrinderRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val mutableState = MutableStateFlow<GrindSettingsUiState>(GrindSettingsUiState.Loading)
    val state: StateFlow<GrindSettingsUiState> = mutableState.asStateFlow()

    private var saving: Job? = null

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
    }

    fun load() {
        mutableState.value = GrindSettingsUiState.Loading
        viewModelScope.launch {
            getHome()
                .flatMap { it.grindSettings(id)?.right() ?: DomainError.NotFound.left() }
                .fold(
                    {
                        val message = it.toPersonalErrorMessage(ErrorMessage.GearNotFound)
                        mutableState.value = GrindSettingsUiState.Error(message)
                    },
                    { show(GrindSettingsForm(it, storedTexts())) },
                )
        }
    }

    private fun show(form: GrindSettingsForm) {
        mutableState.value = GrindSettingsUiState.Content(form)
        // What is typed survives the system ending the app.
        saving?.cancel()
        saving = viewModelScope.launch {
            snapshotFlow { form.typed }.collect { savedState.store(TYPED, it) }
        }
    }

    /** Stores the settings, unless one of them is wrong. */
    fun save() {
        val content = mutableState.value as? GrindSettingsUiState.Content ?: return
        val form = content.form
        if (!content.canEdit || !form.isValid) return
        val references = form.settings.referencesFor(form.usual, now())
        mutableState.value = content.copy(isSending = true, sendError = null)
        viewModelScope.launch {
            val error =
                grinders
                    .saveReferences(id, references)
                    .leftOrNull()
                    ?.toPersonalErrorMessage(ErrorMessage.GearNotFound)
            mutableState.value =
                content.copy(isSending = false, sendError = error, isDone = error == null)
        }
    }

    private fun onLogin() {
        val current = mutableState.value
        if (current == GrindSettingsUiState.Error(ErrorMessage.LoginExpired)) load()
        if (current is GrindSettingsUiState.Content) {
            mutableState.value = current.copy(sendError = current.sendError.afterLogin())
        }
    }

    private fun storedTexts(): Map<MethodId, DialTexts>? = savedState.load(TYPED)

    private companion object {
        const val TYPED = "typed"
    }
}
