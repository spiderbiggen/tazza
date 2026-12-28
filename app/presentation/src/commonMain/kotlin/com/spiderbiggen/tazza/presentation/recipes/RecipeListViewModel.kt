package com.spiderbiggen.tazza.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveRecipeBook
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.StateFlow

/** What the list of recipes shows. */
internal sealed interface RecipeListUiState {
    data object Loading : RecipeListUiState

    data class Error(val message: ErrorMessage) : RecipeListUiState

    data class Content(val book: RecipeBook) : RecipeListUiState
}

/**
 * Shows the recipes on the device, and asks the server for newer ones each time [state] is
 * collected again.
 */
internal class RecipeListViewModel(
    observeBook: ObserveRecipeBook,
    refresher: Refresher,
    private val mapState: MapRecipeListUiState,
) : ViewModel() {
    private val book: StateFlow<Stored<RecipeBook>?> =
        observeBook().stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveRecipeBook.parts) }
    val state: StateFlow<RecipeListUiState> =
        stateFrom(book, refresh.status, onShown = ::load) {
            mapState(book.value.toShow(refresh.status.value))
        }

    /** Asks the server for newer recipes. The ones that are shown stay until those are there. */
    fun load() = refresh.start()
}
