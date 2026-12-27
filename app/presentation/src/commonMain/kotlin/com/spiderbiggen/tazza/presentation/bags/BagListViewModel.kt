package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.usecases.GetBags
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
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
 * Loads the bags each time [state] is collected again, because a brew changes what is left. There
 * is no stop timeout, so a quick return after a change loads them too.
 */
internal class BagListViewModel(
    private val getBags: GetBags,
    private val auth: AuthRepository,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BagListUiState>(BagListUiState.Loading)
    val state: StateFlow<BagListUiState> =
        mutableState
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                BagListUiState.Loading,
            )

    private var loading: Job? = null

    /** Loads the bags. Ones that are already shown stay until the new ones are there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (!auth.isLoggedIn()) {
                mutableState.value = BagListUiState.LoggedOut
                return@launch
            }
            if (mutableState.value !is BagListUiState.Content) {
                mutableState.value = BagListUiState.Loading
            }
            mutableState.value =
                getBags()
                    .fold(
                        { BagListUiState.Error(it.toPersonalErrorMessage()) },
                        { BagListUiState.Content(it, currentDay()) },
                    )
        }
    }
}
