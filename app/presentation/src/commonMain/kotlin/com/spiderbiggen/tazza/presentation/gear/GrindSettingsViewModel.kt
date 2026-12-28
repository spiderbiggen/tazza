package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.GrindSettings
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveHome
import com.spiderbiggen.tazza.domain.usecases.grindSettings
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.isLoginRejected
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer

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
    observeHome: ObserveHome,
    refresher: Refresher,
    private val grinders: GrinderRepository,
    private val auth: AuthRepository,
    savedState: SavedStateHandle,
    private val mapState: MapGrindSettingsUiState,
    private val now: () -> Instant = Clock.System::now,
) : ViewModel() {
    private val form = MutableStateFlow<Stored<GrindSettingsForm?>?>(null)
    private val typed =
        EnteredValues(
            savedState,
            MapSerializer(MethodId.serializer(), DialTexts.serializer()),
        )
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveHome.parts) }
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)
    val state: StateFlow<GrindSettingsUiState> =
        stateFrom(form, refresh.status, status, onShown = ::load) {
            val shown = form.value.toShow(refresh.status.value.during(status.value))
            mapState(shown, status.value)
        }

    private var saving: Job? = null

    init {
        follow(observeHome(), status, ::show)
        viewModelScope.launch { auth.logins.collect { onLogin() } }
    }

    /** Asks the server for newer data. A form that was changed keeps what the user entered. */
    fun load() = refresh.start()

    private fun show(home: Stored<Home>) {
        // Without the rest, a setting could seem to be gone.
        if (home.isComplete)
            form.value = Stored(home.value.grindSettings(id)?.let(::formFor), isComplete = true)
        else if (form.value?.value == null) form.value = Stored(null, isComplete = false)
    }

    /** The form with what the [settings] are now. */
    private fun formFor(settings: GrindSettings): GrindSettingsForm {
        val shown = form.value?.value
        val start = GrindSettingsForm(settings)
        val isUntouched = typed.isUntouched(shown?.typed ?: typed.kept)
        return when {
            shown != null && (!isUntouched || shown.typed == start.typed) ->
                shown.also { it.update(settings) }
            isUntouched -> start.also { typed.startFrom(it.typed) }.also(::keep)
            else -> GrindSettingsForm(settings, typed.kept).also(::keep)
        }
    }

    /** What is typed in the [form] survives the system ending the app. */
    private fun keep(form: GrindSettingsForm) {
        saving?.cancel()
        saving = viewModelScope.launch { snapshotFlow { form.typed }.collect(typed::keep) }
    }

    /** Stores the settings, unless one of them is wrong. */
    fun save() {
        val form = form.value?.value ?: return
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
        if (refresh.status.value.isLoginRejected) refresh.restart()
        status.update { it.afterLogin() }
    }
}
