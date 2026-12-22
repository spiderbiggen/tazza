package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.usecases.EspressoStart
import com.spiderbiggen.tazza.domain.usecases.GetEspressoStart
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** What the log form shows. */
internal sealed interface LogBrewUiState {
    data object Loading : LogBrewUiState

    data class Error(val message: ErrorMessage) : LogBrewUiState

    data class Content(
        val start: EspressoStart,
        val form: LogBrewForm,
        val isSaving: Boolean = false,
        val saveError: ErrorMessage? = null,
        val isSaved: Boolean = false,
    ) : LogBrewUiState {
        /** False from the moment the brew is sent, so what is stored is what the user sees. */
        val canEdit: Boolean
            get() = !isSaving && !isSaved

        val canSave: Boolean
            get() = canEdit && form.canSave(start)
    }
}

/** The form to log an espresso with the bean with this [beanId]. */
internal class LogBrewViewModel(
    private val beanId: BeanId,
    private val getStart: GetEspressoStart,
    private val brews: BrewRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val newAttempt: () -> SaveAttempt = ::createAttempt,
) : ViewModel() {
    private val mutableState = MutableStateFlow<LogBrewUiState>(LogBrewUiState.Loading)

    /**
     * Loads what the form starts from when the screen starts collecting, so a load that failed for
     * lack of a login is repeated after it.
     */
    val state: StateFlow<LogBrewUiState> =
        mutableState
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                LogBrewUiState.Loading,
            )

    /** What is in the text fields. Typing in them changes the form in [state]. */
    val texts = LogBrewTexts()

    private var loading: Job? = null

    init {
        viewModelScope.launch { auth.logins.collect { clearLoginError() } }
        viewModelScope.launch {
            snapshotFlow { texts.copyInto(LogBrewForm()) }.collect { copyTexts() }
        }
    }

    /** Loads what the form starts from, unless that is there or on its way. */
    fun load() {
        if (loading?.isActive == true || mutableState.value is LogBrewUiState.Content) return
        mutableState.value = LogBrewUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                getStart(beanId)
                    .fold(
                        {
                            LogBrewUiState.Error(
                                it.toPersonalErrorMessage(ErrorMessage.BeanNotFound)
                            )
                        },
                        {
                            val form = storedForm().startedFrom(it)
                            texts.show(form)
                            LogBrewUiState.Content(it, form)
                        },
                    )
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
        val brew = content.form.toBrew(beanId, content.start, attempt) ?: return
        store(content.form.copy(attempt = attempt))
        updateContent { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val result = brews.saveBrew(brew)
            updateContent { current ->
                result
                    .fold(
                        { current.copy(saveError = it.toPersonalErrorMessage()) },
                        { current.copy(isSaved = true) },
                    )
                    .copy(isSaving = false)
            }
        }
    }

    private fun store(form: LogBrewForm) {
        savedState[FORM] = Json.encodeToString(form)
        texts.show(form)
        updateContent { it.copy(form = form) }
    }

    /** Brings the form up to date with the fields, or undoes what was typed during a save. */
    private fun copyTexts() {
        val content = mutableState.value as? LogBrewUiState.Content ?: return
        if (content.canEdit) edit { it } else texts.show(content.form)
    }

    private fun clearLoginError() = updateContent {
        if (it.saveError == ErrorMessage.LoginExpired) it.copy(saveError = null) else it
    }

    private fun storedForm(): LogBrewForm =
        savedState.get<String>(FORM)?.let { Json.decodeFromString(it) } ?: LogBrewForm()

    private fun updateContent(change: (LogBrewUiState.Content) -> LogBrewUiState.Content) =
        mutableState.update {
            if (it is LogBrewUiState.Content) change(it) else it
        }

    private companion object {
        const val FORM = "form"
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun createAttempt() = SaveAttempt(Uuid.generateV7().toString(), Clock.System.now())
