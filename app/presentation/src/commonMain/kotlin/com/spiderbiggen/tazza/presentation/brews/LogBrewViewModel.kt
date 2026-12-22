package com.spiderbiggen.tazza.presentation.brews

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.usecases.EspressoStart
import com.spiderbiggen.tazza.domain.usecases.GetEspressoStart
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
        val canSave: Boolean
            get() = !isSaving && !isSaved && form.canSave(start)
    }
}

/** The form to log an espresso with the bean with this [beanId]. */
internal class LogBrewViewModel(
    private val beanId: BeanId,
    private val getStart: GetEspressoStart,
    private val brews: BrewRepository,
    private val savedState: SavedStateHandle,
    private val newAttempt: () -> SaveAttempt = ::createAttempt,
) : ViewModel() {
    private val mutableState = MutableStateFlow<LogBrewUiState>(LogBrewUiState.Loading)
    val state: StateFlow<LogBrewUiState> = mutableState.asStateFlow()

    private var loading: Job? = null

    /**
     * Loads what the form starts from, unless that is there or on its way. Call it when the screen
     * appears, so that it continues after a login.
     */
    fun load() {
        if (loading?.isActive == true || state.value is LogBrewUiState.Content) return
        mutableState.value = LogBrewUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                getStart(beanId)
                    .fold(
                        { LogBrewUiState.Error(it.toFormMessage()) },
                        { LogBrewUiState.Content(it, storedForm().startedFrom(it)) },
                    )
        }
    }

    /** Applies [change] to what the user entered. */
    fun edit(change: (LogBrewForm) -> LogBrewForm) = updateContent { content ->
        val form = change(content.form)
        savedState[FORM] = Json.encodeToString(form)
        content.copy(form = form)
    }

    /** Call it when the user goes to log in again, after which the error no longer applies. */
    fun clearSaveError() = updateContent { it.copy(saveError = null) }

    /**
     * Stores the brew. Every attempt uses the id and time of the first, so trying again after a
     * lost response does not store it twice.
     */
    fun save() {
        val content = (state.value as? LogBrewUiState.Content)?.takeIf { it.canSave } ?: return
        val attempt = content.form.attempt ?: newAttempt()
        val brew = content.form.toBrew(beanId, content.start, attempt) ?: return
        edit { it.copy(attempt = attempt) }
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

private fun DomainError.toFormMessage() =
    if (this == DomainError.NotFound) ErrorMessage.BeanNotFound else toPersonalErrorMessage()

@OptIn(ExperimentalUuidApi::class)
private fun createAttempt() = SaveAttempt(Uuid.generateV7().toString(), Clock.System.now())
