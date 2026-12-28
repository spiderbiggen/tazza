package com.spiderbiggen.tazza.presentation.beans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.usecases.GetBeanBrews
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.brews.BrewsUiState
import com.spiderbiggen.tazza.presentation.brews.MapBrewsUiState
import com.spiderbiggen.tazza.presentation.stateFrom
import kotlinx.coroutines.Job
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
 * Loads the bean with this [id] when created and after a change in the catalog, and the user's
 * brews of it each time [brews] is collected again.
 */
internal class BeanDetailViewModel(
    private val id: BeanId,
    private val getBeanDetail: GetBeanDetail,
    private val auth: AuthRepository,
    private val getBeanBrews: GetBeanBrews,
    private val changes: CatalogChanges,
    private val mapState: MapBeanDetailUiState,
    private val mapBrews: MapBrewsUiState,
) : ViewModel() {
    private val loaded = MutableStateFlow<Either<DomainError, BeanDetail>?>(null)
    val state: StateFlow<BeanDetailUiState> = stateFrom(loaded) { mapState(loaded.value) }

    private val user = MutableStateFlow<User?>(null)

    /** True when the user may change the bean. The server still refuses it when others use it. */
    val canChange: StateFlow<Boolean> =
        stateFrom(loaded, user) {
            val bean = loaded.value?.getOrNull()?.bean
            bean != null && user.value?.mayChange(bean.createdBy) == true
        }

    private val hasLogin = MutableStateFlow(false)
    private val loadedBrews = MutableStateFlow<Either<DomainError, BeanBrews>?>(null)

    /**
     * The user's brews. They load each time the screen starts collecting, because a brew may have
     * been logged or the user logged in since.
     */
    val brews: StateFlow<BrewsUiState> =
        stateFrom(hasLogin, loadedBrews, onShown = ::loadBrews) {
            mapBrews(hasLogin.value, loadedBrews.value)
        }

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
            hasLogin.value = isLoggedIn()
            if (!hasLogin.value || loadedBrews.value?.isLeft() == true) loadedBrews.value = null
            if (hasLogin.value) loadedBrews.value = getBeanBrews(id)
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
        if (loaded.value?.isLeft() == true) loaded.value = null
        loading = viewModelScope.launch { loaded.value = getBeanDetail(id) }
    }
}
