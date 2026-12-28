package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.isSameBarcode
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveCatalog
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.Refresh
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.load
import com.spiderbiggen.tazza.presentation.stateFrom
import com.spiderbiggen.tazza.presentation.stateWhileSubscribed
import com.spiderbiggen.tazza.presentation.store
import com.spiderbiggen.tazza.presentation.toShow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** What the catalog screen shows for this [selection]. */
internal data class CatalogUiState(
    val selection: CatalogSelection = CatalogSelection(),
    val content: CatalogContent = CatalogContent.Loading,
)

internal sealed interface CatalogContent {
    data object Loading : CatalogContent

    data class Failed(val message: ErrorMessage) : CatalogContent

    /**
     * The [matches] of the selection. [hasBags] is true when it is known which beans the user has
     * an open bag of, [hasBeanFilter] when a filter for beans is chosen, and [isIncomplete] when a
     * part of the catalog could not be loaded. [user] is null when nobody is logged in or it is not
     * known who.
     */
    data class Loaded(
        val matches: CatalogMatches,
        val options: BeanFilterOptions = BeanFilterOptions(),
        val hasBags: Boolean = false,
        val hasBeanFilter: Boolean = false,
        val isIncomplete: Boolean = false,
        val user: User? = null,
    ) : CatalogContent
}

/** What the catalog has for a barcode. */
internal sealed interface FoundBarcode {
    data object Unknown : FoundBarcode

    data class OneBean(val id: BeanId) : FoundBarcode

    data object SeveralBeans : FoundBarcode
}

/**
 * Shows the catalog on the device, and asks the server for a newer one each time [state] is
 * collected again. Searching and filtering happen here.
 */
internal class CatalogViewModel(
    observeCatalog: ObserveCatalog,
    bags: BagRepository,
    private val refresher: Refresher,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val mapState: MapCatalogUiState,
) : ViewModel() {
    private val selection = MutableStateFlow(storedSelection())

    private val catalog: StateFlow<Stored<LoadedCatalog?>?> =
        observeCatalog()
            .map { stored -> stored.map { it?.let(::LoadedCatalog) } }
            .stateWhileSubscribed(viewModelScope, null)
    private val refresh = Refresh(viewModelScope) { refresher.refresh(ObserveCatalog.parts) }

    /** The beans of the user's open bags, or null when those are not known. */
    private val openBagBeans: StateFlow<Set<BeanId>?> =
        bags
            .bags()
            .map { stored ->
                val open = stored.value.filter { !it.isFinished }
                open.map { it.beanId }.toSet().takeIf { stored.isComplete }
            }
            .stateWhileSubscribed(viewModelScope, null)
    private val bagsRefresh = Refresh(viewModelScope) { refresher.refresh(setOf(DataPart.Bags)) }

    private val user = MutableStateFlow<User?>(null)

    /** What is in the search field. Typing in it changes the selection in [state]. */
    val search = TextFieldState(selection.value.query)

    /** The catalog and the selection. */
    val state: StateFlow<CatalogUiState> =
        stateFrom(
            selection,
            catalog,
            refresh.status,
            openBagBeans,
            user,
            onShown = ::onShown,
        ) {
            mapState(selection.value, shownCatalog(), PersonalPart(openBagBeans.value, user.value))
        }

    init {
        viewModelScope.launch {
            snapshotFlow { search.text.toString() }
                .collect { text ->
                    select { it.copy(query = text) }
                }
        }
    }

    private fun shownCatalog() = catalog.value.toShow(refresh.status.value, showsPart = true)

    /** True when this device has a login. The server may still reject it. */
    suspend fun isLoggedIn(): Boolean = auth.isLoggedIn()

    /** Changes what is searched for and filtered on. */
    fun select(change: (CatalogSelection) -> CatalogSelection) {
        val changed = change(selection.value)
        savedState.store(SELECTION, changed)
        selection.value = changed
        search.show(changed.query)
    }

    /** Looks for beans with this [barcode]. When several have it, the catalog shows those. */
    fun find(barcode: String): FoundBarcode {
        val beans = catalog.value?.value?.catalog?.beans.orEmpty().map { it.bean }
        val found = beans.filter { bean ->
            bean.barcode?.let { isSameBarcode(it, barcode) } == true
        }
        return when (found.size) {
            0 -> FoundBarcode.Unknown
            1 -> FoundBarcode.OneBean(found.first().id)
            else -> {
                // Without the zeros, so it matches however each was stored.
                select { CatalogSelection(barcode.trimStart('0'), CatalogType.Beans) }
                FoundBarcode.SeveralBeans
            }
        }
    }

    /** Asks the server for the catalog again. */
    fun retry() = refresh.start()

    private fun onShown() {
        refresh.start()
        viewModelScope.launch {
            val isLoggedIn = auth.isLoggedIn()
            if (isLoggedIn) bagsRefresh.start()
            user.value = if (isLoggedIn) auth.getUser().getOrNull() else null
        }
    }

    private fun storedSelection(): CatalogSelection =
        savedState.load(SELECTION) ?: CatalogSelection()

    private companion object {
        const val SELECTION = "selection"
    }
}
