package com.spiderbiggen.tazza.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.usecases.GetRecipeBook
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.stateFrom
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the list of recipes shows. */
internal sealed interface RecipeListUiState {
    data object Loading : RecipeListUiState

    data class Error(val message: ErrorMessage) : RecipeListUiState

    data class Content(val book: RecipeBook) : RecipeListUiState
}

/** Loads the recipes each time [state] is collected again, because the form changes them. */
internal class RecipeListViewModel(
    private val getBook: GetRecipeBook,
    private val mapState: MapRecipeListUiState,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, RecipeBook>?>(null)
    val state: StateFlow<RecipeListUiState> =
        stateFrom(loaded, onShown = ::load) { mapState(loaded.value) }

    private var loading: Job? = null

    /** Loads the recipes. What is already shown stays until the new ones are there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (loaded.value?.isLeft() == true) loaded.value = null
            loaded.value = getBook()
        }
    }
}
