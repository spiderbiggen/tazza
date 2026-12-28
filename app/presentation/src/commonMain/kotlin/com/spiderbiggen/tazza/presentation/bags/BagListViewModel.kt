package com.spiderbiggen.tazza.presentation.bags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.usecases.GetBags
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.today
import kotlinx.coroutines.Job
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

/** Loads the bags each time [state] is collected again, because a brew changes what is left. */
internal class BagListViewModel(
    private val getBags: GetBags,
    private val auth: AuthRepository,
    private val mapState: MapBagListUiState,
    private val currentDay: () -> LocalDate = ::today,
) : ViewModel() {
    private val isLoggedIn = MutableStateFlow(true)
    private val loaded = MutableStateFlow<Either<DomainError, Bags>?>(null)
    val state: StateFlow<BagListUiState> =
        stateFrom(isLoggedIn, loaded, onShown = ::load) {
            mapState(isLoggedIn.value, loaded.value, currentDay())
        }

    private var loading: Job? = null

    /** Loads the bags. Ones that are already shown stay until the new ones are there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            isLoggedIn.value = auth.isLoggedIn()
            if (!isLoggedIn.value || loaded.value?.isLeft() == true) loaded.value = null
            if (isLoggedIn.value) loaded.value = getBags()
        }
    }
}
