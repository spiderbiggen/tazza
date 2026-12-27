package com.spiderbiggen.tazza.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.usecases.GetRecipeBook
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the list of recipes shows. */
internal sealed interface RecipeListUiState {
    data object Loading : RecipeListUiState

    data class Error(val message: ErrorMessage) : RecipeListUiState

    data class Content(val book: RecipeBook) : RecipeListUiState
}

/** Loads the recipes each time [state] is collected again, because the form changes them. */
internal class RecipeListViewModel(private val getBook: GetRecipeBook) : ViewModel() {
    private val mutableState = MutableStateFlow<RecipeListUiState>(RecipeListUiState.Loading)
    val state: StateFlow<RecipeListUiState> =
        mutableState
            .onStart { load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                RecipeListUiState.Loading,
            )

    private var loading: Job? = null

    /** Loads the recipes. What is already shown stays until the new ones are there. */
    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            if (mutableState.value is RecipeListUiState.Error) {
                mutableState.value = RecipeListUiState.Loading
            }
            mutableState.value =
                getBook()
                    .fold(
                        { RecipeListUiState.Error(it.toPersonalErrorMessage()) },
                        { RecipeListUiState.Content(it) },
                    )
        }
    }
}
