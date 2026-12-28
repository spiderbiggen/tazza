package com.spiderbiggen.tazza.presentation.brews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBrewStart
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.RefreshStatus
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.StateFlow

/** What the screen of a brew shows. */
internal sealed interface BrewDetailUiState {
    data object Loading : BrewDetailUiState

    data class Error(val message: ErrorMessage) : BrewDetailUiState

    /** The [brew], with [start] for the names of what it refers to. */
    data class Content(val brew: Brew, val start: BrewStart) : BrewDetailUiState
}

/**
 * Shows the brew with this [id] as it is on the device, and asks the server for newer data each
 * time [state] is collected again.
 */
internal class BrewDetailViewModel(
    beanId: BeanId,
    private val id: BrewId,
    observeStart: ObserveBrewStart,
    refresher: Refresher,
    private val mapState: MapBrewDetailUiState,
) : ViewModel() {
    private val start: StateFlow<Stored<BrewStart?>?> =
        observeStart(beanId, null).stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveBrewStart.parts) }
    val state: StateFlow<BrewDetailUiState> =
        stateFrom(start, refresh.status, onShown = ::load) {
            val shown = start.value.toShow(refresh.status.value)
            // One that is missing may be on its way from the server.
            val isMissing = shown?.getOrNull()?.brews?.none { it.id == id } == true
            val isRefreshing = refresh.status.value is RefreshStatus.Running
            mapState(id, shown.takeUnless { isMissing && isRefreshing })
        }

    /** Asks the server for newer data. What is already shown stays until that is there. */
    fun load() = refresh.start()
}
