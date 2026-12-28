package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBags
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toShow
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** What My bags shows. */
internal sealed interface BagListUiState {
    data object LoggedOut : BagListUiState

    data object Loading : BagListUiState

    /** The user's [bags], with the status they have [today]. */
    data class Content(val bags: Bags, val today: LocalDate) : BagListUiState

    data class Error(val message: ErrorMessage) : BagListUiState
}

/**
 * Shows the bags on the device, and asks the server for newer ones each time [state] is collected
 * again.
 */
internal class BagListViewModel(
    observeBags: ObserveBags,
    private val refresher: Refresher,
    private val auth: AuthRepository,
    private val mapState: MapBagListUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val isLoggedIn = MutableStateFlow(true)
    private val bags: StateFlow<Stored<Bags>?> =
        observeBags().stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveBags.parts) }
    val state: StateFlow<BagListUiState> =
        stateFrom(isLoggedIn, bags, refresh.status, onShown = ::load) {
            mapState(isLoggedIn.value, bags.value.toShow(refresh.status.value), currentDay())
        }

    /** Asks the server for newer bags. The ones that are shown stay until those are there. */
    fun load() {
        viewModelScope.launch {
            isLoggedIn.value = auth.isLoggedIn()
            if (isLoggedIn.value) refresh.start()
        }
    }
}
