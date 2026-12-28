package com.spiderbiggen.tazza.presentation.gear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveGear
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the Gear screen shows. */
internal sealed interface GearUiState {
    data object LoggedOut : GearUiState

    data object Loading : GearUiState

    data class Content(val gear: Gear) : GearUiState

    data class Error(val message: ErrorMessage) : GearUiState
}

/**
 * Shows the user's gear on the device, and asks the server for newer data each time [state] is
 * collected again.
 */
internal class GearViewModel(
    observeGear: ObserveGear,
    private val refresher: Refresher,
    private val auth: AuthRepository,
    private val mapState: MapGearUiState,
) : ViewModel() {
    private val isLoggedIn = MutableStateFlow(true)
    private val gear: StateFlow<Stored<Gear>?> =
        observeGear().stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveGear.parts) }
    val state: StateFlow<GearUiState> =
        stateFrom(isLoggedIn, gear, refresh.status, onShown = ::load) {
            mapState(isLoggedIn.value, gear.value.toShow(refresh.status.value))
        }

    /** Asks the server for newer data. What is already shown stays until that is there. */
    fun load() {
        viewModelScope.launch {
            isLoggedIn.value = auth.isLoggedIn()
            if (isLoggedIn.value) refresh.start()
        }
    }
}
