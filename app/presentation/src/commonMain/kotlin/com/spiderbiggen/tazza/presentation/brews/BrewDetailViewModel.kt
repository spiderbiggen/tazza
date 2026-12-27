package com.spiderbiggen.tazza.presentation.brews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.usecases.GetBrewStart
import com.spiderbiggen.tazza.domain.usecases.toCorrect
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the screen of a brew shows. */
internal sealed interface BrewDetailUiState {
    data object Loading : BrewDetailUiState

    data class Error(val message: ErrorMessage) : BrewDetailUiState

    /** The [brew], with [start] for the names of what it refers to. */
    data class Content(val brew: Brew, val start: BrewStart) : BrewDetailUiState
}

/**
 * Loads the brew with this [id] each time [state] is collected again, because the form on top of
 * the screen changes it.
 */
internal class BrewDetailViewModel(
    private val beanId: BeanId,
    private val id: BrewId,
    private val getStart: GetBrewStart,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BrewDetailUiState>(BrewDetailUiState.Loading)
    val state: StateFlow<BrewDetailUiState> =
        mutableState
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                BrewDetailUiState.Loading,
            )

    private var loading: Job? = null

    /** Loads the brew. What is already shown stays until the new data is there. */
    fun load() {
        if (mutableState.value !is BrewDetailUiState.Content) {
            mutableState.value = BrewDetailUiState.Loading
        }
        loading?.cancel()
        loading = viewModelScope.launch {
            mutableState.value =
                getStart(beanId, null)
                    .fold(
                        {
                            BrewDetailUiState.Error(
                                it.toPersonalErrorMessage(ErrorMessage.BeanNotFound)
                            )
                        },
                        { start ->
                            start.brews
                                .find { it.id == id }
                                ?.let { BrewDetailUiState.Content(it, start.toCorrect(it)) }
                                ?: BrewDetailUiState.Error(ErrorMessage.BrewNotFound)
                        },
                    )
        }
    }
}
