package com.spiderbiggen.tazza.presentation.brews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.usecases.GetBrewStart
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.stateFrom
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val mapState: MapBrewDetailUiState,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, BrewStart>?>(null)
    val state: StateFlow<BrewDetailUiState> =
        stateFrom(loaded, onShown = ::load) { mapState(id, loaded.value) }

    private var loading: Job? = null

    /** Loads the brew. What is already shown stays until the new data is there. */
    fun load() {
        // A brew that is gone is looked for again, like one that failed to load.
        if (mapState(id, loaded.value) !is BrewDetailUiState.Content) loaded.value = null
        loading?.cancel()
        loading = viewModelScope.launch { loaded.value = getStart(beanId, null) }
    }
}
