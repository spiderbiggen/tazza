package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.toErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the bean detail screen shows. */
internal sealed interface BeanDetailUiState {
    data object Loading : BeanDetailUiState

    data class Content(val detail: BeanDetail) : BeanDetailUiState

    data class Error(val message: ErrorMessage) : BeanDetailUiState
}

/**
 * Loads the bean with this [id] once when created, and the user's brews of it each time [brews] is
 * collected again.
 */
internal class BeanDetailViewModel(
    private val id: BeanId,
    private val getBeanDetail: GetBeanDetail,
    private val auth: AuthRepository,
    private val brewLog: BrewRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BeanDetailUiState>(BeanDetailUiState.Loading)
    val state: StateFlow<BeanDetailUiState> = mutableState.asStateFlow()

    private val mutableBrews = MutableStateFlow<BrewsUiState>(BrewsUiState.LoggedOut)

    /**
     * The user's brews. They load each time the screen starts collecting, because a brew may have
     * been logged or the user logged in since.
     */
    val brews: StateFlow<BrewsUiState> =
        mutableBrews
            .onStart { loadBrews() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                BrewsUiState.LoggedOut,
            )

    private var loading: Job? = null
    private var loadingBrews: Job? = null

    init {
        load()
    }

    /** Loads the bean again, unless a load is still running. */
    fun retry() = load()

    /** True when this device has a login. The server may still reject it. */
    suspend fun isLoggedIn(): Boolean = auth.isLoggedIn()

    /** Loads the brews. Ones that are already shown stay until the new ones are there. */
    fun loadBrews() {
        loadingBrews?.cancel()
        loadingBrews = viewModelScope.launch {
            if (!isLoggedIn()) {
                mutableBrews.value = BrewsUiState.LoggedOut
                return@launch
            }
            if (mutableBrews.value !is BrewsUiState.Content) {
                mutableBrews.value = BrewsUiState.Loading
            }
            mutableBrews.value =
                brewLog
                    .getBrews(id)
                    .fold(
                        { BrewsUiState.Error(it.toPersonalErrorMessage()) },
                        { BrewsUiState.Content(it.toImmutableList()) },
                    )
        }
    }

    private fun load() {
        if (loading?.isActive == true) return
        mutableState.value = BeanDetailUiState.Loading
        loading = viewModelScope.launch {
            mutableState.value =
                getBeanDetail(id)
                    .fold(
                        {
                            BeanDetailUiState.Error(
                                it.toErrorMessage(notFound = ErrorMessage.BeanNotFound)
                            )
                        },
                        { BeanDetailUiState.Content(it) },
                    )
        }
    }
}
