package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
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
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the screen with the grind settings of a grinder shows. */
internal sealed interface GrindSettingsUiState {
    data object Loading : GrindSettingsUiState

    data class Error(val message: ErrorMessage) : GrindSettingsUiState

    /** The [form], and [sendError] when it could not be stored. */
    data class Content(
        val form: GrindSettingsForm,
        val canEdit: Boolean = true,
        val isSending: Boolean = false,
        val sendError: ErrorMessage? = null,
        val isDone: Boolean = false,
    ) : GrindSettingsUiState
}

/** The usual settings of the user's grinder with this [id]. */
internal class GrindSettingsViewModel(
    private val id: UserGrinderId,
    private val getHome: GetHome,
    private val grinders: GrinderRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapGrindSettingsUiState,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, GrindSettingsForm>?>(null)
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<GrindSettingsUiState> =
        stateFrom(loaded, status) { mapState(loaded.value, status.value) }

    private var saving: Job? = null

    init {
        load()
        viewModelScope.launch { auth.logins.collect { onLogin() } }
    }

    fun load() {
        loaded.value = null
        viewModelScope.launch {
            loaded.value =
                getHome()
                    .flatMap { it.grindSettings(id)?.right() ?: DomainError.NotFound.left() }
                    .map { GrindSettingsForm(it, storedTexts()) }
                    .onRight(::keep)
        }
    }

    /** What is typed in the [form] survives the system ending the app. */
    private fun keep(form: GrindSettingsForm) {
        saving?.cancel()
        saving = viewModelScope.launch {
            snapshotFlow { form.typed }.collect { savedState.store(TYPED, it) }
        }
    }

    /** Stores the settings, unless one of them is wrong. */
    fun save() {
        val form = loaded.value?.getOrNull() ?: return
        if (!status.value.allowsEdit() || !form.isValid) return
        val references = form.settings.referencesFor(form.usual, now())
        status.value = SendStatus.Sending
        viewModelScope.launch {
            status.value =
                grinders
                    .saveReferences(id, references)
                    .fold(
                        {
                            SendStatus.Failed(it.toPersonalErrorMessage(ErrorMessage.GearNotFound))
                        },
                        { SendStatus.Done },
                    )
        }
    }

    private fun onLogin() {
        if (loaded.value?.leftOrNull() == DomainError.Unauthorized) load()
        status.update { it.afterLogin() }
    }

    private fun storedTexts(): Map<MethodId, DialTexts>? = savedState.load(TYPED)

    private companion object {
        const val TYPED = "typed"
    }
}
