package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.domain.usecases.GetBrewStart
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.afterLogin
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.newId
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the log form shows. */
internal sealed interface LogBrewUiState {
    data object Loading : LogBrewUiState

    data class Error(val message: ErrorMessage) : LogBrewUiState

    data class Content(
        val start: BrewStart,
        val form: LogBrewForm,
        val isSaving: Boolean = false,
        val saveError: ErrorMessage? = null,
        /** Why a grinder that may have been added is not here yet. */
        val grinderError: ErrorMessage? = null,
        /** Whether the brew is stored or deleted. */
        val isDone: Boolean = false,
        val isDeleted: Boolean = false,
        /** Whether the brew was logged before. */
        val isCorrection: Boolean = false,
    ) : LogBrewUiState {
        /** False from the moment the brew is sent, so what is stored is what the user sees. */
        val canEdit: Boolean
            get() = !isSaving && !isDone

        val canSave: Boolean
            get() = canEdit && form.canSave(start)
    }
}

/**
 * The bean to log a brew with, and the bag it is from and the [plan] for it if they are known. With
 * a [brewId] it is to correct that brew.
 */
internal data class BrewSource(
    val beanId: BeanId,
    val bagId: BagId?,
    val plan: BrewPlan? = null,
    val brewId: BrewId? = null,
)

/** The form to log a brew from [source], or to correct one. */
internal class LogBrewViewModel(
    private val source: BrewSource,
    private val getStart: GetBrewStart,
    private val brews: BrewRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val newAttempt: () -> SaveAttempt = ::createAttempt,
) : ViewModel() {
    private val mutableState = MutableStateFlow<LogBrewUiState>(LogBrewUiState.Loading)

    /**
     * Loads what the form starts from when the screen starts collecting, so a load that failed for
     * lack of a login is repeated after it. It has no stop timeout: a quick return with a new
     * grinder must load it, and a loaded form is not loaded again anyway.
     */
    val state: StateFlow<LogBrewUiState> =
        mutableState
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(),
                LogBrewUiState.Loading,
            )

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = LogBrewTexts()

    private var loading: Job? = null

    init {
        viewModelScope.launch {
            auth.logins.collect {
                updateContent {
                    it.copy(saveError = it.saveError.afterLogin())
                }
            }
        }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(LogBrewForm()) }.collect { copyTexts() }
        }
    }

    /**
     * Loads what the form starts from, unless that is there or on its way. It is loaded again after
     * the user went to add a grinder.
     */
    fun load() {
        if (loading?.isActive == true) return
        (mutableState.value as? LogBrewUiState.Content)?.let {
            if (it.form.newGrinderId != null) loadAddedGrinder()
            return
        }
        mutableState.value = LogBrewUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                getStart(source.beanId, source.bagId)
                    .fold(
                        {
                            LogBrewUiState.Error(
                                it.toPersonalErrorMessage(ErrorMessage.BeanNotFound)
                            )
                        },
                        { loaded ->
                            val start = loaded.forSource(source)
                            if (start == null) LogBrewUiState.Error(ErrorMessage.BrewNotFound)
                            else {
                                val form =
                                    storedForm().startedFrom(start, source).withAddedGrinder(start)
                                savedState.store(FORM, form)
                                texts.show(form)
                                LogBrewUiState.Content(
                                    start,
                                    form,
                                    isCorrection = source.brewId != null,
                                )
                            }
                        },
                    )
        }
    }

    /** Gives the id to add a grinder with, by which this form recognises it afterwards. */
    fun startAddingGrinder(): UserGrinderId? {
        edit { if (it.newGrinderId == null) it.copy(newGrinderId = newId()) else it }
        val content = mutableState.value as? LogBrewUiState.Content
        return content?.form?.newGrinderId?.let(::UserGrinderId)
    }

    /** Loads the grinders again while the form stays, and chooses the new one if it is there. */
    private fun loadAddedGrinder() {
        updateContent { it.copy(grinderError = null) }
        loading = viewModelScope.launch {
            getStart(source.beanId, source.bagId)
                .onLeft { error ->
                    updateContent { it.copy(grinderError = error.toPersonalErrorMessage()) }
                }
                .onRight { loaded ->
                    val start = loaded.forSource(source) ?: loaded
                    updateContent { it.copy(start = start) }
                    edit { it.withAddedGrinder(start) }
                }
        }
    }

    /** Applies [change] to what the user entered, unless that is being saved. */
    fun edit(change: (LogBrewForm) -> LogBrewForm) {
        val content = mutableState.value as? LogBrewUiState.Content
        if (content?.canEdit == true) store(change(texts.copyInto(content.form)))
    }

    /**
     * Stores the brew. Every attempt uses the id and time of the first, so trying again after a
     * lost response does not store it twice.
     */
    fun save() {
        copyTexts()
        val content =
            (mutableState.value as? LogBrewUiState.Content)?.takeIf { it.canSave } ?: return
        val attempt = content.form.attempt ?: newAttempt()
        val brew = content.form.toBrew(source.beanId, content.start, attempt) ?: return
        store(content.form.copy(attempt = attempt))
        send { brews.saveBrew(brew) }
    }

    /** Deletes the brew that is corrected. */
    fun delete() {
        val content = mutableState.value as? LogBrewUiState.Content
        val id = source.brewId
        if (id != null && content?.canEdit == true) send(isDeletion = true) { brews.deleteBrew(id) }
    }

    private fun send(
        isDeletion: Boolean = false,
        request: suspend () -> Either<DomainError, Unit>,
    ) {
        updateContent { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result = request()
            updateContent { current ->
                result
                    .fold(
                        {
                            val message = it.toPersonalErrorMessage(ErrorMessage.BrewNotFound)
                            current.copy(saveError = message)
                        },
                        { current.copy(isDone = true, isDeleted = isDeletion) },
                    )
                    .copy(isSaving = false)
            }
        }
    }

    private fun store(form: LogBrewForm) {
        savedState.store(FORM, form)
        texts.show(form)
        updateContent { it.copy(form = form) }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        val content = mutableState.value as? LogBrewUiState.Content ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }

    private fun storedForm(): LogBrewForm = savedState.load(FORM) ?: LogBrewForm()

    private fun updateContent(change: (LogBrewUiState.Content) -> LogBrewUiState.Content) =
        mutableState.update {
            if (it is LogBrewUiState.Content) change(it) else it
        }

    private companion object {
        const val FORM = "form"
    }
}

private fun createAttempt() = SaveAttempt(newId(), Clock.System.now())
