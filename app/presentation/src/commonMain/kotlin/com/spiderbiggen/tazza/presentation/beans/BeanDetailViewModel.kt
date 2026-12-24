package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.domain.usecases.GetBeanBrews
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.STOP_TIMEOUT_MILLIS
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.brews.toUiState
import com.spiderbiggen.tazza.presentation.toErrorMessage
import com.spiderbiggen.tazza.presentation.toPersonalErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
 * Loads the bean with this [id] when created and after a change in the catalog, and the user's
 * brews of it each time [brews] is collected again.
 */
internal class BeanDetailViewModel(
    private val id: BeanId,
    private val getBeanDetail: GetBeanDetail,
    private val auth: AuthRepository,
    private val getBeanBrews: GetBeanBrews,
    private val changes: CatalogChanges,
) : ViewModel() {
    private val mutableState = MutableStateFlow<BeanDetailUiState>(BeanDetailUiState.Loading)
    val state: StateFlow<BeanDetailUiState> = mutableState.asStateFlow()

    private val user = MutableStateFlow<User?>(null)

    /** True when the user may change the bean. The server still refuses it when others use it. */
    val canChange: StateFlow<Boolean> =
        combine(state, user) { shown, user ->
                val bean = (shown as? BeanDetailUiState.Content)?.detail?.bean
                bean != null && user?.mayChange(bean.createdBy) == true
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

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
        loadUser()
        viewModelScope.launch { auth.logins.collect { loadUser() } }
        viewModelScope.launch { changes.changes.collect { load() } }
    }

    /** Loads the bean again, unless a load is still running. */
    fun retry() {
        if (loading?.isActive == true) return
        load()
        loadUser()
    }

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
                getBeanBrews(id)
                    .fold(
                        { BrewsUiState.Error(it.toPersonalErrorMessage()) },
                        { it.toUiState() },
                    )
        }
    }

    private fun loadUser() {
        viewModelScope.launch {
            user.value = if (isLoggedIn()) auth.getUser().getOrNull() else null
        }
    }

    /** Loads the bean. One that is already shown stays until the new one is there. */
    private fun load() {
        // One that started before a change may not have it.
        loading?.cancel()
        if (state.value !is BeanDetailUiState.Content) {
            mutableState.value = BeanDetailUiState.Loading
        }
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
