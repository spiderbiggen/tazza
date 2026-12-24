package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.usecases.Catalog
import com.spiderbiggen.tazza.domain.usecases.GetCatalog
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.show
import com.spiderbiggen.tazza.presentation.toErrorMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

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
     * an open bag of, and [isIncomplete] when a part of the catalog could not be loaded.
     */
    data class Loaded(
        val matches: CatalogMatches,
        val options: BeanFilterOptions = BeanFilterOptions(),
        val hasBags: Boolean = false,
        val isIncomplete: Boolean = false,
    ) : CatalogContent
}

/**
 * Loads the catalog when created and after a bean is saved, so returning to it does not load it
 * again. Searching and filtering happen here, on what was loaded.
 */
internal class CatalogViewModel(
    private val getCatalog: GetCatalog,
    private val beans: BeanRepository,
    private val bags: BagRepository,
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val selection = MutableStateFlow(storedSelection())

    /** Null while the catalog is loading. */
    private val catalog = MutableStateFlow<Either<ErrorMessage, Catalog>?>(null)

    /** Null when the user is logged out or the bags could not be loaded. */
    private val openBagBeans = MutableStateFlow<Set<BeanId>?>(null)

    /** What is in the search field. Typing in it changes the selection in [state]. */
    val search = TextFieldState(selection.value.query)

    /**
     * The catalog and the selection. Each time the screen is shown the bags are loaded, and the
     * catalog too when it could not be updated before.
     */
    val state: StateFlow<CatalogUiState> =
        combine(selection, catalog, openBagBeans, ::toUiState)
            .onStart {
                if (isOutdated && loading?.isActive != true) load()
                loadBags()
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(),
                CatalogUiState(selection.value),
            )

    private var loading: Job? = null

    /** True from the moment a bean is saved until the catalog has been loaded since. */
    private var isOutdated = false

    init {
        load()
        viewModelScope.launch {
            beans.saves.collect {
                isOutdated = true
                load()
            }
        }
        viewModelScope.launch {
            snapshotFlow { search.text.toString() }
                .collect { text ->
                    select { it.copy(query = text) }
                }
        }
    }

    /** True when this device has a login. The server may still reject it. */
    suspend fun isLoggedIn(): Boolean = auth.isLoggedIn()

    /** Changes what is searched for and filtered on. */
    fun select(change: (CatalogSelection) -> CatalogSelection) {
        val changed = change(selection.value)
        savedState[SELECTION] = Json.encodeToString(changed)
        selection.value = changed
        search.show(changed.query)
    }

    /** Loads the catalog again, unless a load is still running. */
    fun retry() {
        if (loading?.isActive == true) return
        if (catalog.value?.isLeft() == true) catalog.value = null
        load()
    }

    /** Loads the catalog. What is already shown stays until the new one is there. */
    private fun load() {
        // One that started before a bean was saved may not have it.
        loading?.cancel()
        loading = viewModelScope.launch {
            val loaded = getCatalog().mapLeft { it.toErrorMessage() }
            if (loaded.isRight()) isOutdated = false
            if (loaded.isRight() || catalog.value?.isRight() != true) catalog.value = loaded
        }
    }

    private fun loadBags() {
        viewModelScope.launch {
            openBagBeans.value =
                if (!auth.isLoggedIn()) null
                else
                    bags.getBags().getOrNull()?.let { all ->
                        all.filter { !it.isFinished }.mapTo(mutableSetOf()) { it.beanId }
                    }
        }
    }

    private fun storedSelection(): CatalogSelection =
        savedState.get<String>(SELECTION)?.let { Json.decodeFromString(it) } ?: CatalogSelection()

    private companion object {
        const val SELECTION = "selection"
    }
}

private fun toUiState(
    selection: CatalogSelection,
    catalog: Either<ErrorMessage, Catalog>?,
    openBagBeans: Set<BeanId>?,
): CatalogUiState =
    CatalogUiState(
        selection,
        catalog?.fold(
            { CatalogContent.Failed(it) },
            {
                CatalogContent.Loaded(
                    matches = selection.applyTo(it, openBagBeans),
                    options = it.beanFilterOptions(),
                    hasBags = openBagBeans != null,
                    isIncomplete = it.isIncomplete,
                )
            },
        ) ?: CatalogContent.Loading,
    )
