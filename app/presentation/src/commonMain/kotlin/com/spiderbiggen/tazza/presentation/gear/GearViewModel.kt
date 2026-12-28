package com.spiderbiggen.tazza.presentation.gear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.usecases.GetGear
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.stateFrom
import kotlinx.coroutines.Job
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

/** Loads the user's gear each time [state] is collected again, because the forms change it. */
internal class GearViewModel(
    private val getGear: GetGear,
    private val auth: AuthRepository,
    private val mapState: MapGearUiState,
) : ViewModel() {
    private val isLoggedIn = MutableStateFlow(true)
    private val loaded = MutableStateFlow<Either<DomainError, Gear>?>(null)
    val state: StateFlow<GearUiState> =
        stateFrom(isLoggedIn, loaded, onShown = ::load) { mapState(isLoggedIn.value, loaded.value) }

    private var loading: Job? = null

    /** Loads the gear. What is already shown stays until the new data is there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            isLoggedIn.value = auth.isLoggedIn()
            if (!isLoggedIn.value || loaded.value?.isLeft() == true) loaded.value = null
            if (isLoggedIn.value) loaded.value = getGear()
        }
    }
}
