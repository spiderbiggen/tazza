package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.usecases.GetBrewStart
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.SendStatus
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val getStart: GetBrewStart,
    private val brews: BrewRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapLogBrewUiState,
    private val newAttempt: () -> SaveAttempt = ::createAttempt,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, LoadedStart>?>(null)
    private val form = MutableStateFlow(LogBrewForm())
    private val status = MutableStateFlow<SendStatus>(SendStatus.Idle)

    /**
     * Loads what the form starts from when the screen starts collecting, so a load that failed for
     * lack of a login is repeated after it. A loaded form is not loaded again, except to find a
     * grinder that was added.
     */
    val state: StateFlow<LogBrewUiState> =
        stateFrom(loaded, form, status, onShown = ::load, current = ::current)

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = LogBrewTexts()

    private var loading: Job? = null

    init {
        viewModelScope.launch { auth.logins.collect { status.update { it.afterLogin() } } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(LogBrewForm()) }.collect { copyTexts() }
        }
    }

    private fun current() =
        mapState(isCorrection = source.brewId != null, loaded.value, form.value, status.value)

    private fun content() = current() as? LogBrewUiState.Content

    /**
     * Loads what the form starts from, unless that is there or on its way. It is loaded again after
     * the user went to add a grinder.
     */
    fun load() {
        if (loading?.isActive == true) return
        content()?.let {
            if (it.form.newGrinderId != null) loadAddedGrinder()
            return
        }
        loaded.value = null
        loading = viewModelScope.launch {
            loaded.value =
                getStart(source.beanId, source.bagId).map { found ->
                    val start = found.forSource(source)
                    if (start != null) {
                        val stored = savedState.load(FORM) ?: LogBrewForm()
                        store(stored.startedFrom(start, source).withAddedGrinder(start))
                    }
                    LoadedStart(start)
                }
        }
    }

    /** Gives the id to add a grinder with, by which this form recognises it afterwards. */
    fun startAddingGrinder(): UserGrinderId? {
        edit { if (it.newGrinderId == null) it.copy(newGrinderId = UserGrinderId(newId())) else it }
        return content()?.form?.newGrinderId
    }

    /** Loads the grinders again while the form stays, and chooses the new one if it is there. */
    private fun loadAddedGrinder() {
        loaded.update { old -> old?.map { it.copy(grinderError = null) } }
        loading = viewModelScope.launch {
            getStart(source.beanId, source.bagId)
                .onLeft { error ->
                    val message = error.toPersonalErrorMessage()
                    loaded.update { old -> old?.map { it.copy(grinderError = message) } }
                }
                .onRight { found ->
                    val start = found.forSource(source) ?: found
                    loaded.value = LoadedStart(start).right()
                    edit { it.withAddedGrinder(start) }
                }
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (LogBrewForm) -> LogBrewForm) {
        val content = content()
        if (content?.canEdit == true) store(change(texts.copyInto(content.form)))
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
        store(content.form.copy(attempt = attempt))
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

    private fun store(changed: LogBrewForm) {
        savedState.store(FORM, changed)
        texts.show(changed)
        form.value = changed
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        val content = content() ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }

    private companion object {
        const val FORM = "form"
    }
}

private fun createAttempt() = SaveAttempt(BrewId(newId()), Clock.System.now())
