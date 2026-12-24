package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.domain.usecases.GetBeans
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the bean list screen shows. */
internal sealed interface BeanListUiState {
    data object Loading : BeanListUiState

    /** The catalog's [beans], which may be empty. */
    data class Content(val beans: ImmutableList<BeanWithRoaster>) : BeanListUiState

    data class Error(val message: ErrorMessage) : BeanListUiState
}

/**
 * Loads the beans when created and after one is saved, so returning to the list does not reload it.
 */
internal class BeanListViewModel(
    private val getBeans: GetBeans,
    private val beans: BeanRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BeanListUiState>(BeanListUiState.Loading)

    /** The beans. When they could not be updated, that is tried again when the screen is shown. */
    val state: StateFlow<BeanListUiState> =
        mutableState
            .onStart { if (isOutdated && loading?.isActive != true) load() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                BeanListUiState.Loading,
            )

    private var loading: Job? = null

    /** True from the moment a bean is saved until the list has been loaded since. */
    private var isOutdated = false

    init {
        load()
        viewModelScope.launch {
            beans.saves.collect {
                isOutdated = true
                load()
            }
        }
    }

    /** True when this device has a login. The server may still reject it. */
    suspend fun isLoggedIn(): Boolean = auth.isLoggedIn()

    /** Loads the beans again, unless a load is still running. */
    fun retry() {
        if (loading?.isActive == true) return
        mutableState.value = BeanListUiState.Loading
        load()
    }

    /** Loads the beans. Ones that are already shown stay until the new ones are there. */
    private fun load() {
        // One that started before a bean was saved may not have it.
        loading?.cancel()
        loading = viewModelScope.launch {
            getBeans()
                .onLeft { error ->
                    if (mutableState.value !is BeanListUiState.Content) {
                        mutableState.value = BeanListUiState.Error(error.toErrorMessage())
                    }
                }
                .onRight {
                    isOutdated = false
                    mutableState.value = BeanListUiState.Content(it.toImmutableList())
                }
        }
    }
}
