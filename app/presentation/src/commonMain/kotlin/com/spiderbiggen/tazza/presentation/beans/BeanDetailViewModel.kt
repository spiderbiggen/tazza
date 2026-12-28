package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBeanBrews
import com.spiderbiggen.tazza.domain.usecases.ObserveBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.brews.MapBrewsUiState
import com.spiderbiggen.tazza.presentation.refreshWithBean
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What the bean detail screen shows. */
internal sealed interface BeanDetailUiState {
    data object Loading : BeanDetailUiState

    data class Content(val detail: BeanDetail) : BeanDetailUiState

    data class Error(val message: ErrorMessage) : BeanDetailUiState
}

/**
 * Shows the bean with this [id] and the user's brews of it as they are on the device. It asks the
 * server for newer data each time [state] or [brews] is collected again.
 */
internal class BeanDetailViewModel(
    private val id: BeanId,
    observeBeanDetail: ObserveBeanDetail,
    private val auth: AuthRepository,
    observeBeanBrews: ObserveBeanBrews,
    private val refresher: Refresher,
    private val mapState: MapBeanDetailUiState,
    private val mapBrews: MapBrewsUiState,
) : ViewModel() {
    private val detail: StateFlow<Stored<BeanDetail?>?> =
        observeBeanDetail(id).stateWhileSubscribed(viewModelScope, null)
    private val refresh =
        Refresh(viewModelScope) { refresher.refreshWithBean(id, ObserveBeanDetail.parts) }
    val state: StateFlow<BeanDetailUiState> =
        stateFrom(detail, refresh.status, onShown = refresh::start) {
            mapState(detail.value.toShow(refresh.status.value))
        }

    private val user = MutableStateFlow<User?>(null)

    /** True when the user may change the bean. The server still refuses it when others use it. */
    val canChange: StateFlow<Boolean> =
        stateFrom(detail, user) {
            val bean = detail.value?.value?.bean
            bean != null && user.value?.mayChange(bean.createdBy) == true
        }

    private val hasLogin = MutableStateFlow(false)
    private val ownBrews: StateFlow<Stored<BeanBrews>?> =
        observeBeanBrews(id).stateWhileSubscribed(viewModelScope, null)
    private val brewsRefresh = Refresh(viewModelScope) { refresher.refresh(ObserveBeanBrews.parts) }

    /** The user's brews of the bean. */
    val brews: StateFlow<BrewsUiState> =
        stateFrom(hasLogin, ownBrews, brewsRefresh.status, onShown = ::loadBrews) {
            mapBrews(hasLogin.value, ownBrews.value.toShow(brewsRefresh.status.value))
        }

    init {
        loadUser()
        viewModelScope.launch { auth.logins.collect { loadUser() } }
    }

    /** Asks the server for the bean again. */
    fun retry() {
        refresh.start()
        loadUser()
    }

    /** True when this device has a login. The server may still reject it. */
    suspend fun isLoggedIn(): Boolean = auth.isLoggedIn()

    /** Asks the server for newer brews. The ones that are shown stay until those are there. */
    fun loadBrews() {
        viewModelScope.launch {
            hasLogin.value = isLoggedIn()
            if (hasLogin.value) brewsRefresh.start()
        }
    }

    private fun loadUser() {
        viewModelScope.launch {
            user.value = if (isLoggedIn()) auth.getUser().getOrNull() else null
        }
    }
}
