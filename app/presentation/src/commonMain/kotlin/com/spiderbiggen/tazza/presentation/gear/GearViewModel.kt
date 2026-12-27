package com.spiderbiggen.tazza.presentation.gear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.usecases.GetGear
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

/** What the Gear screen shows. */
internal sealed interface GearUiState {
    data object LoggedOut : GearUiState

    data object Loading : GearUiState

    data class Content(val gear: Gear) : GearUiState

    data class Error(val message: ErrorMessage) : GearUiState
}

/** Loads the user's gear each time [state] is collected again, because the forms change it. */
internal class GearViewModel(private val getGear: GetGear, private val auth: AuthRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow<GearUiState>(GearUiState.Loading)
    val state: StateFlow<GearUiState> =
        mutableState.onStart { load() }.stateWhileSubscribed(viewModelScope, GearUiState.Loading)

    private var loading: Job? = null

    /** Loads the gear. What is already shown stays until the new data is there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (!auth.isLoggedIn()) {
                mutableState.value = GearUiState.LoggedOut
                return@launch
            }
            if (mutableState.value !is GearUiState.Content) {
                mutableState.value = GearUiState.Loading
            }
            mutableState.value =
                getGear()
                    .fold(
                        { GearUiState.Error(it.toPersonalErrorMessage()) },
                        { GearUiState.Content(it) },
                    )
        }
    }
}
