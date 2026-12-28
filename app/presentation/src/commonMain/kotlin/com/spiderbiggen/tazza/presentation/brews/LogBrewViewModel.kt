package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBrewStart
import com.spiderbiggen.tazza.presentation.EnteredValues
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.RefreshStatus
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.StoredForm
import com.spiderbiggen.tazza.presentation.follow
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.toShow
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the log form shows. */
internal sealed interface LogBrewUiState {
    data object Loading : LogBrewUiState

    data class Error(val message: ErrorMessage) : LogBrewUiState

    data class Content(
        val start: BrewStart,
        val form: LogBrewForm,
        /** False from the moment the brew is sent, so what is stored is what the user sees. */
        val canEdit: Boolean = true,
        val canSave: Boolean = false,
        val isSaving: Boolean = false,
        val saveError: ErrorMessage? = null,
        /** Why a grinder that may have been added is not here yet. */
        val grinderError: ErrorMessage? = null,
        /** Whether the brew is stored or deleted. */
        val isDone: Boolean = false,
        val isDeleted: Boolean = false,
        /** Whether the brew was logged before. */
        val isCorrection: Boolean = false,
    ) : LogBrewUiState
}

/** The form to log a brew from [source], or to correct one. */
internal class LogBrewViewModel(
    private val source: BrewSource,
    observeStart: ObserveBrewStart,
    refresher: Refresher,
    private val brews: BrewRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapLogBrewUiState,
    private val newAttempt: () -> SaveAttempt = ::createAttempt,
) : ViewModel() {
    private val loaded = MutableStateFlow<Stored<LoadedStart?>?>(null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveBrewStart.parts) }

    /** The grinder the user went to add, until it is there. */
    private val newGrinder = savedState.getStateFlow<String?>(NEW_GRINDER, null)
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = LogBrewTexts()
    private val entered =
        StoredForm(EnteredValues(savedState, LogBrewForm.serializer()), texts, LogBrewForm())
    val state: StateFlow<LogBrewUiState> =
        stateFrom(
            loaded,
            entered.form,
            refresh.status,
            newGrinder,
            status,
            onShown = ::load,
            current = ::current,
        )

    init {
        follow(observeStart(source.beanId, source.bagId), status, ::show)
        viewModelScope.launch { auth.logins.collect { status.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(LogBrewForm()) }.collect { copyTexts() }
        }
    }

    private fun current(): LogBrewUiState {
        val shown = loaded.value.toShow(refresh.status.value.during(status.value))
        val grinderError = refresh.status.value.takeIf { newGrinder.value != null }?.error()
        // A brew that is missing may be on its way from the server.
        val isMissing = shown?.getOrNull()?.let { it.start == null } == true
        val isRefreshing = refresh.status.value is RefreshStatus.Running
        return mapState(
            isCorrection = source.brewId != null,
            shown
                .takeUnless { isMissing && isRefreshing }
                ?.map { it.copy(grinderError = grinderError) },
            entered.form.value,
            status.value,
        )
    }

    private fun content() = current() as? LogBrewUiState.Content

    /** Asks the server for newer data. A form that was changed keeps what the user entered. */
    fun load() = refresh.start()

    private fun show(found: Stored<BrewStart?>) {
        val start = found.value?.takeIf { found.isComplete }?.forSource(source)
        if (start != null) {
            // Newer values go in the form before the screen shows it.
            entered.follow(LogBrewForm().startedFrom(start, source))
            chooseAddedGrinder(start)
        }
        loaded.value = found.map { it?.let { LoadedStart(it.forSource(source)) } }
    }

    /** Gives the id to add a grinder with, by which this form recognises it afterwards. */
    fun startAddingGrinder(): UserGrinderId? {
        if (content()?.canEdit != true) return null
        // The system can end the app while the other form is open.
        entered.keep(entered.current())
        val id = newGrinder.value ?: newId().also { savedState[NEW_GRINDER] = it }
        return UserGrinderId(id)
    }

    private fun chooseAddedGrinder(start: BrewStart) {
        val id = newGrinder.value?.let(::UserGrinderId) ?: return
        val form = entered.current().withAddedGrinder(id, start) ?: return
        entered.keep(form)
        savedState[NEW_GRINDER] = null
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (LogBrewForm) -> LogBrewForm) {
        val content = content()
        if (content?.canEdit == true) entered.keep(change(entered.current()))
    }

    /**
     * Stores the brew. Every attempt uses the id and time of the first, so trying again after a
     * lost response does not store it twice.
     */
    fun save() {
        copyTexts()
        val content = content()?.takeIf { it.canSave } ?: return
        val attempt = content.form.attempt ?: newAttempt()
        val brew = content.form.toBrew(source.beanId, content.start, attempt) ?: return
        entered.keep(content.form.copy(attempt = attempt))
        send { brews.saveBrew(brew) }
    }

    /** Deletes the brew that is corrected. */
    fun delete() {
        val id = source.brewId
        if (id != null && content()?.canEdit == true)
            send(SendStatus.Deleted) { brews.deleteBrew(id) }
    }

    private fun send(
        success: SendStatus = SendStatus.Done,
        request: suspend () -> Either<DomainError, Unit>,
    ) {
        status.value = SendStatus.Sending
        viewModelScope.launch {
            status.value =
                request()
                    .fold(
                        {
                            SendStatus.Failed(it.toPersonalErrorMessage(ErrorMessage.BrewNotFound))
                        },
                        { success },
                    )
        }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        val content = content() ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }

    private companion object {
        const val NEW_GRINDER = "newGrinder"
    }
}

private fun createAttempt() = SaveAttempt(BrewId(newId()), Clock.System.now())

/** Why something that the user went to add may not be here yet. */
private fun RefreshStatus.error(): ErrorMessage? =
    (this as? RefreshStatus.Finished)?.failures?.values?.firstOrNull()?.toPersonalErrorMessage()
