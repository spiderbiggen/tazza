package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.domain.usecases.GetBeans
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the bean list screen shows. */
internal sealed interface BeanListUiState {
    data object Loading : BeanListUiState

    /** The catalog's [beans], which may be empty. */
    data class Content(val beans: ImmutableList<BeanWithRoaster>) : BeanListUiState

    data class Error(val message: ErrorMessage) : BeanListUiState
}

/** Loads the beans once when created, so returning to the list does not reload it. */
internal class BeanListViewModel(private val getBeans: GetBeans) : ViewModel() {
    private val mutableState = MutableStateFlow<BeanListUiState>(BeanListUiState.Loading)
    val state: StateFlow<BeanListUiState> = mutableState.asStateFlow()

    private var loading: Job? = null

    init {
        load()
    }

    /** Loads the beans again, unless a load is still running. */
    fun retry() = load()

    private fun load() {
        if (loading?.isActive == true) return
        mutableState.value = BeanListUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                getBeans()
                    .fold(
                        { BeanListUiState.Error(it.toErrorMessage()) },
                        { BeanListUiState.Content(it.toImmutableList()) },
                    )
        }
    }
}
